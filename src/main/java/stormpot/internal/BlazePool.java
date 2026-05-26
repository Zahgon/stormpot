/*
 * Copyright © Chris Vest (mr.chrisvest@gmail.com)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package stormpot.internal;

import stormpot.Allocator;
import stormpot.Completion;
import stormpot.Expiration;
import stormpot.ManagedPool;
import stormpot.MetricsRecorder;
import stormpot.Pool;
import stormpot.PoolBuilder;
import stormpot.PoolException;
import stormpot.PoolTap;
import stormpot.Poolable;
import stormpot.Timeout;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.Objects;
import java.util.concurrent.LinkedTransferQueue;
import java.util.concurrent.TimeUnit;

/**
 * BlazePool is a highly optimised {@link Pool} implementation that consists of
 * a queues of Poolable instances, the access to which is made faster with
 * clever use of ThreadLocals.
 * <p>
 * Object allocation always happens in a dedicated thread, off-loading the
 * cost of allocating the pooled objects. This leads to reduced deviation
 * in the times it takes claim method to complete, provided the pool is not
 * depleted.
 * <p>
 * BlazePool optimises for the case where the same threads need to claim and
 * release objects over and over again. On the other hand, if the releasing
 * thread tends to differ from the claiming thread, then the major optimisation
 * in BlazePool is defeated, and performance regresses to a slow-path that is
 * limited by contention on a blocking queue.
 *
 * @author Chris Vest
 * @param <T> The type of {@link Poolable} managed by this pool.
 */
public final class BlazePool<T extends Poolable> implements Pool<T>, ManagedPool {

    private static final VarHandle SHUTDOWN;

    private static final VarHandle VIRT_THR_TAP;

    static {
        try {
            MethodHandles.Lookup lookup = MethodHandles.lookup();
            SHUTDOWN = lookup.findVarHandle(BlazePool.class, "shutdown", boolean.class).withInvokeExactBehavior();
            VIRT_THR_TAP = lookup.findVarHandle(BlazePool.class, "virtualThreadSafeTap", BlazePoolVirtualThreadSafeTap.class).withInvokeExactBehavior();
        } catch (NoSuchFieldException | IllegalAccessException e) {
            throw new AssertionError("Failed to initialise the shutdown VarHandle.", e);
        }
    }

    private static final Exception SHUTDOWN_POISON = new PoisonException("Stormpot Poison: Shutdown");

    static final Exception EXPLICIT_EXPIRE_POISON = new PoisonException("Stormpot Poison: Expired");

    private final LinkedTransferQueue<BSlot<T>> live;

    private final RefillPile<T> disregardPile;

    private final RefillPile<T> newAllocations;

    private final AllocationController<T> allocator;

    private final ThreadLocal<BSlotCache<T>> tlr;

    private final Expiration<? super T> deallocRule;

    private final MetricsRecorder metricsRecorder;

    private final boolean optimizeForMemory;

    // Assigned via VarHandle
    @SuppressWarnings("unused")
    private volatile BlazePoolVirtualThreadSafeTap<T> virtualThreadSafeTap;

    /**
     * A special slot used to signal that the pool has been shut down.
     */
    private final BSlot<T> poisonPill;

    // Accessed via VarHandle
    @SuppressWarnings("unused")
    private volatile boolean shutdown;

    /**
     * Construct a new BlazePool instance based on the given {@link PoolBuilder}.
     * @param builder The pool configuration to use.
     * @param factory The allocation process that builds the {@link AllocationController} used by this pool.
     */
    public BlazePool(PoolBuilderImpl<T> builder, AllocationProcess factory) {
        live = new LinkedTransferQueue<>();
        disregardPile = new RefillPile<>(live);
        newAllocations = new RefillPile<>(live);
        optimizeForMemory = builder.isOptimizeForReducedMemoryUsage();
        tlr = new ThreadLocalBSlotCache<>(optimizeForMemory);
        poisonPill = new BSlot<>(live, null);
        poisonPill.poison = SHUTDOWN_POISON;
        deallocRule = builder.getExpiration();
        metricsRecorder = builder.getMetricsRecorder();
        allocator = factory.buildAllocationController(live, disregardPile, newAllocations, builder, poisonPill);
    }

    @Override
    public T claim(Timeout timeout) throws PoolException, InterruptedException {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public T tryClaim() throws PoolException {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    T claim(Timeout timeout, BSlotCache<T> cache) throws PoolException, InterruptedException {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    T tryClaim(BSlotCache<T> cache) throws PoolException {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    T tlrClaim(BSlotCache<T> cache) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    private T slowClaim(BSlotCache<T> cache) throws PoolException {
        BSlot<T> slot;
        slot = newAllocations.pop();
        for (; ; ) {
            if (slot == null) {
                slot = live.poll();
            }
            if (slot == null) {
                // No blocking when the queue is empty.
                disregardPile.refill();
                return null;
            } else if (slot.live2claim()) {
                if (isValid(slot, cache, false)) {
                    cache.slot = slot;
                    return slot.obj;
                }
            } else {
                disregardPile.push(slot);
            }
        }
    }

    private T slowClaim(Timeout timeout, BSlotCache<T> cache) throws PoolException, InterruptedException {
        // The slow-path for claim is in its own method to allow the fast-path to
        // inline separately. At this point, taking a performance hit is
        // inevitable anyway, so we're allowed a bit more leeway.
        BSlot<T> slot;
        long startNanos = NanoClock.nanoTime();
        long timeoutNanos = timeout.getTimeoutInBaseUnit();
        long timeoutLeft = timeoutNanos;
        TimeUnit baseUnit = timeout.getBaseUnit();
        long maxWaitQuantum = baseUnit.convert(100, TimeUnit.MILLISECONDS);
        do {
            checkShutDown();
            slot = newAllocations.pop();
            if (slot == null) {
                long pollWait = Math.min(timeoutLeft, maxWaitQuantum);
                slot = live.poll(pollWait, baseUnit);
            }
            if (slot == null) {
                disregardPile.refill();
            } else if (slot.live2claim()) {
                if (isValid(slot, cache, false)) {
                    cache.slot = slot;
                    return slot.obj;
                }
            } else {
                disregardPile.push(slot);
            }
            timeoutLeft = NanoClock.timeoutLeft(startNanos, timeoutNanos);
        } while (timeoutLeft > 0);
        return null;
    }

    void checkShutDown() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    private boolean isValid(BSlot<T> slot, BSlotCache<T> cache, boolean isTlr) {
        if (slot.poison != null) {
            handleUncommonInvalidation(slot, cache, isTlr);
            return false;
        }
        try {
            if (deallocRule.hasExpired(slot)) {
                handleCommonInvalidation(slot, cache, null);
                return false;
            }
            return true;
        } catch (Throwable ex) {
            handleCommonInvalidation(slot, cache, ex);
            return false;
        }
    }

    private void handleUncommonInvalidation(BSlot<T> slot, BSlotCache<T> cache, boolean isTlr) {
        Throwable poison = slot.poison;
        if (poison == SHUTDOWN_POISON) {
            // The poison pill means the pool has been shut down. The pill was
            // transitioned from live to claimed just prior to this check, so we
            // must transition it back to live and put it back into the live-queue
            // before throwing our exception.
            // Because we always throw when we see it, it will never become a
            // tlr-slot, and so we don't need to worry about transitioning from
            // tlr-claimed to live.
            slot.claim2live();
            live.offer(poisonPill);
            throw new IllegalStateException("Pool has been shut down");
        } else {
            kill(slot, cache);
            if (!isTlr && poison != EXPLICIT_EXPIRE_POISON) {
                throw new PoolException("Allocation failed", poison);
            }
        }
    }

    private void handleCommonInvalidation(BSlot<T> slot, BSlotCache<T> cache, Throwable exception) {
        kill(slot, cache);
        if (exception != null) {
            String msg = "Got exception when checking whether an object had expired";
            throw new PoolException(msg, exception);
        }
    }

    private void kill(BSlot<T> slot, BSlotCache<T> cache) {
        // The use of claim2dead() here ensures that we don't put slots into the
        // dead-queue more than once. Many threads might have this as their
        // TLR-slot and try to tlr-claim it, but only when a slot has been normally
        // claimed, that is, pulled off the live-queue, can it be put into the
        // dead-queue. This helps ensure that a slot will only ever be in at most
        // one queue.
        if (slot.isClaimed()) {
            slot.claim2dead();
            allocator.offerDeadSlot(slot);
        } else {
            slot.claimTlr2live();
            cache.slot = null;
        }
    }

    @Override
    public Completion shutdown() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public Completion switchAllocator(Allocator<T> replacementAllocator) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public void setTargetSize(long size) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public long getTargetSize() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public ManagedPool getManagedPool() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public PoolTap<T> getThreadSafeTap() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @SuppressWarnings("unchecked")
    @Override
    public PoolTap<T> getVirtualThreadSafeTap() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public PoolTap<T> getSingleThreadedTap() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public long getAllocationCount() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public long getFailedAllocationCount() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public boolean isShutDown() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public double getObjectLifetimePercentile(double percentile) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public double getAllocationLatencyPercentile(double percentile) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public double getAllocationFailureLatencyPercentile(double percentile) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public double getReallocationLatencyPercentile(double percentile) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public double getReallocationFailureLatencyPercentile(double percentile) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public double getDeallocationLatencyPercentile(double percentile) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public long getLeakedObjectsCount() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public long getCurrentAllocatedCount() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public long getCurrentInUseCount() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }
}
