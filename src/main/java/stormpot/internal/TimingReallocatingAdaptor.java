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
import stormpot.MetricsRecorder;
import stormpot.Poolable;
import stormpot.Reallocator;
import stormpot.Slot;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;

class TimingReallocatingAdaptor<T extends Poolable> extends ReallocatingAdaptor<T> implements Reallocator<T> {

    final MetricsRecorder metricsRecorder;

    TimingReallocatingAdaptor(Allocator<T> allocator, MetricsRecorder metricsRecorder) {
        super(allocator);
        this.metricsRecorder = metricsRecorder;
    }

    @Override
    public T allocate(Slot slot) throws Exception {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public CompletionStage<T> allocateAsync(Slot slot) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public void deallocate(T poolable) throws Exception {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public CompletionStage<Void> deallocateAsync(T poolable) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    static long start() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    static long elapsedMillis(long start) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Attach the given {@code whenComplete} callback to the given {@code stage}, such that it runs before any other
     * callbacks that are later attached to the returned stage.
     * @param stage The stage to attach the callback to.
     * @param action The callback to run.
     * @return The stage that will run subsequently attached callbacks after the given callback.
     * @param <T> The result type of the stage.
     */
    static <T> CompletionStage<T> whenCompleteFirst(CompletionStage<T> stage, BiConsumer<? super T, Throwable> action) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }
}
