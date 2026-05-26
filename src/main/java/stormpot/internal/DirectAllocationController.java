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
import stormpot.PoolBuilder;
import stormpot.Poolable;
import java.util.concurrent.LinkedTransferQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * The {@link AllocationController} that implements the {@link AllocationProcessMode#DIRECT} mode.
 * @param <T> The concrete poolable type.
 */
public final class DirectAllocationController<T extends Poolable> extends AllocationController<T> {

    private final LinkedTransferQueue<BSlot<T>> live;

    private final BSlot<T> poisonPill;

    private final long size;

    private final AtomicLong shutdownState;

    private final AtomicLong poisonedSlots;

    private final StackCompletion shutdownCompletion;

    DirectAllocationController(LinkedTransferQueue<BSlot<T>> live, RefillPile<T> disregardPile, PoolBuilder<T> builder, BSlot<T> poisonPill) {
        this.live = live;
        this.poisonPill = poisonPill;
        this.size = builder.getSize();
        poisonedSlots = new AtomicLong();
        Allocator<T> allocator = builder.getAllocator();
        boolean optimizeForMemory = builder.isOptimizeForReducedMemoryUsage();
        for (long i = 0; i < size; i++) {
            BSlot<T> slot = optimizeForMemory ? new BSlot<>(live, poisonedSlots) : new BSlotPadded<>(live, poisonedSlots);
            try {
                slot.obj = allocator.allocate(slot);
                slot.createdNanos = System.nanoTime();
                slot.dead2live();
            } catch (Exception e) {
                throw new RuntimeException("Unexpected exception.", e);
            }
            live.offer(slot);
        }
        shutdownState = new AtomicLong(size);
        shutdownCompletion = new StackCompletion(timeout -> {
            if (Thread.interrupted()) {
                throw new InterruptedException("Interrupted while waiting for pool shut down to complete.");
            }
            TimeUnit unit = timeout == null ? null : timeout.getBaseUnit();
            long timeoutNanos = timeout == null ? 0 : timeout.getTimeoutInBaseUnit();
            long startNanos = NanoClock.nanoTime();
            long timeoutLeft = timeoutNanos;
            disregardPile.refill();
            BSlot<T> slot;
            while (shutdownState.get() > 0 && (slot = (unit == null ? live.take() : live.poll(timeoutLeft, unit))) != null) {
                if (slot != poisonPill) {
                    shutdownState.getAndDecrement();
                }
                disregardPile.refill();
                timeoutLeft = NanoClock.timeoutLeft(startNanos, timeoutNanos);
            }
            live.offer(poisonPill);
            return shutdownState.get() == 0;
        });
    }

    @Override
    Completion shutdown() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    Completion switchAllocator(Allocator<T> replacementAllocator) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    void offerDeadSlot(BSlot<T> slot) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    void setTargetSize(long size) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    long getTargetSize() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    long getAllocationCount() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    long getFailedAllocationCount() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    long countLeakedObjects() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public long allocatedSize() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    long inUse() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }
}
