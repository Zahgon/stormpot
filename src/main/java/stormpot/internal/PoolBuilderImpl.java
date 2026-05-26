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
import stormpot.Expiration;
import stormpot.MetricsRecorder;
import stormpot.Pool;
import stormpot.PoolBuilder;
import stormpot.Poolable;
import stormpot.Reallocator;
import java.util.Map;
import java.util.concurrent.ThreadFactory;
import static java.util.Objects.requireNonNull;
import static java.util.concurrent.TimeUnit.MINUTES;
import static stormpot.Expiration.after;
import static stormpot.Expiration.never;
import static stormpot.internal.AllocationProcessMode.DIRECT;
import static stormpot.internal.AllocationProcessMode.INLINE;
import static stormpot.internal.AllocationProcessMode.THREADED;

/**
 * The {@link PoolBuilder} implementation.
 * @param <T> The concrete poolable type.
 */
public final class PoolBuilderImpl<T extends Poolable> implements PoolBuilder<T> {

    /**
     * The default thread builder.
     * <p>
     * This thread builder creates numbered threads named with a "Stormpot-" prefix.
     * <p>
     * The threads created are virtual unless the {@code stormpot.usePlatformThreads} system property
     * is set to {@code "true"}.
     */
    public static final Thread.Builder THREAD_BUILDER = (Boolean.getBoolean("stormpot.usePlatformThreads") ? Thread.ofPlatform() : Thread.ofVirtual()).name("Stormpot-", 1).inheritInheritableThreadLocals(false);

    /**
     * The default thread factory, derived from the {@linkplain #THREAD_BUILDER default thread builder}.
     */
    public static final ThreadFactory THREAD_FACTORY = THREAD_BUILDER.factory();

    /**
     * Mapping of {@link AllocationProcessMode} to the pool builder default settings.
     */
    public static final Map<AllocationProcessMode, PoolBuilderDefaults> DEFAULTS = Map.of(THREADED, new PoolBuilderDefaults(after(8, 10, MINUTES), THREAD_FACTORY, false, true, 1000, true, 1), INLINE, new PoolBuilderDefaults(after(8, 10, MINUTES), THREAD_FACTORY, false, false, 0, true, 1), DIRECT, new PoolBuilderDefaults(never(), THREAD_FACTORY, false, false, 0, true, 1));

    /**
     * Mapping of {@link AllocationProcessMode} to the pool builder permissions, deciding what settings can be changed.
     */
    public static final Map<AllocationProcessMode, PoolBuilderPermissions> PERMISSIONS = Map.of(THREADED, new PoolBuilderPermissions(true, true, true, true, true, true), INLINE, new PoolBuilderPermissions(true, true, true, false, false, false), DIRECT, new PoolBuilderPermissions(false, true, false, false, false, false));

    private final AllocationProcess allocationProcess;

    private final PoolBuilderPermissions permissions;

    private Allocator<T> allocator;

    private long size = 10;

    private Expiration<? super T> expiration;

    private MetricsRecorder metricsRecorder;

    private ThreadFactory threadFactory;

    private boolean preciseLeakDetectionEnabled;

    private boolean backgroundExpirationEnabled;

    private int backgroundExpirationCheckDelay;

    private boolean optimizeForMemory;

    private int allocationConcurrency;

    /**
     * Build a new empty {@code PoolBuilder} object.
     * @param allocationProcess The allocation process to use.
     * @param allocator The allocator instance to use.
     */
    public PoolBuilderImpl(AllocationProcess allocationProcess, Allocator<T> allocator) {
        requireNonNull(allocator, "The Allocator cannot be null.");
        requireNonNull(allocationProcess, "The AllocationProcess cannot be null.");
        this.allocator = allocator;
        this.allocationProcess = allocationProcess;
        this.permissions = PERMISSIONS.get(allocationProcess.getMode());
        PoolBuilderDefaults defaults = DEFAULTS.get(allocationProcess.getMode());
        this.expiration = defaults.expiration;
        this.threadFactory = defaults.threadFactory;
        this.preciseLeakDetectionEnabled = defaults.preciseLeakDetectionEnabled;
        this.backgroundExpirationEnabled = defaults.backgroundExpirationEnabled;
        this.backgroundExpirationCheckDelay = defaults.backgroundExpirationCheckDelay;
        this.optimizeForMemory = defaults.optimizeForMemory;
        this.allocationConcurrency = defaults.allocationConcurrency;
    }

    @Override
    public synchronized PoolBuilder<T> setSize(long size) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public synchronized long getSize() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @SuppressWarnings("unchecked")
    @Override
    public synchronized <X extends Poolable> PoolBuilder<X> setAllocator(Allocator<X> allocator) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public synchronized Allocator<T> getAllocator() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public synchronized Reallocator<T> getReallocator() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public synchronized PoolBuilder<T> setExpiration(Expiration<? super T> expiration) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public synchronized Expiration<? super T> getExpiration() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public synchronized PoolBuilder<T> setMetricsRecorder(MetricsRecorder metricsRecorder) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public synchronized MetricsRecorder getMetricsRecorder() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public synchronized ThreadFactory getThreadFactory() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public synchronized PoolBuilder<T> setThreadFactory(ThreadFactory factory) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public synchronized boolean isPreciseLeakDetectionEnabled() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public synchronized PoolBuilder<T> setPreciseLeakDetectionEnabled(boolean enabled) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public synchronized boolean isBackgroundExpirationEnabled() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public synchronized PoolBuilder<T> setBackgroundExpirationEnabled(boolean enabled) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public synchronized int getBackgroundExpirationCheckDelay() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public synchronized PoolBuilder<T> setBackgroundExpirationCheckDelay(int delay) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public synchronized boolean isOptimizeForReducedMemoryUsage() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public synchronized PoolBuilder<T> setOptimizeForReducedMemoryUsage(boolean reduceMemoryUsage) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public synchronized int getMaxConcurrentAllocations() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public synchronized PoolBuilder<T> setMaxConcurrentAllocations(int allocationConcurrency) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @SuppressWarnings("unchecked")
    @Override
    public synchronized PoolBuilderImpl<T> clone() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public synchronized Pool<T> build() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Get a {@link Reallocator} from this pool builder, possibly by adapting the configured {@link Allocator}.
     * @return A {@link Reallocator} instance, either the one given to the pool builder, or a new adapted instance.
     */
    public synchronized Reallocator<T> getAdaptedReallocator() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    private void checkPermission(boolean permission, String fieldDescription) {
        if (!permission) {
            String message = "The " + allocationProcess.getMode() + " allocation process does " + "not support configuring the " + fieldDescription + ".";
            throw new IllegalStateException(message);
        }
    }
}
