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
import stormpot.Poolable;
import java.util.concurrent.LinkedTransferQueue;
import java.util.concurrent.ThreadFactory;

/**
 * The {@link AllocationController} implementation for the {@link AllocationProcessMode#THREADED} mode.
 * @param <T> The concrete poolable type.
 */
public final class ThreadedAllocationController<T extends Poolable> extends AllocationController<T> {

    private final BAllocThread<T> allocator;

    private final Thread allocatorThread;

    ThreadedAllocationController(LinkedTransferQueue<BSlot<T>> live, RefillPile<T> disregardPile, RefillPile<T> newAllocations, PoolBuilderImpl<T> builder, BSlot<T> poisonPill) {
        allocator = new BAllocThread<>(live, disregardPile, newAllocations, builder, poisonPill);
        ThreadFactory factory = builder.getThreadFactory();
        allocatorThread = factory.newThread(allocator);
        allocatorThread.start();
    }

    @Override
    public Completion shutdown() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    Completion switchAllocator(Allocator<T> replacementAllocator) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public void offerDeadSlot(BSlot<T> slot) {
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
    public long getAllocationCount() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public long getFailedAllocationCount() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public long countLeakedObjects() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public long allocatedSize() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public long inUse() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }
}
