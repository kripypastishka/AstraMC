// SPDX-License-Identifier: GPL-3.0-or-later
package dev.astramc.core;
import java.util.Objects;
import java.util.concurrent.*;
import java.util.function.Supplier;
import java.util.function.BooleanSupplier;

/** Explicit asynchronous routing abstraction. Owner adapter must provide a real ownership check. */
public final class OwnerDispatcher {
    private final Semaphore slots;
    public OwnerDispatcher(int maxPending) {
        if (maxPending < 1) throw new IllegalArgumentException();
        slots = new Semaphore(maxPending);
    }
    public <T> CompletableFuture<T> submit(Executor owner, BooleanSupplier owns, Supplier<T> work) {
        Objects.requireNonNull(owner); Objects.requireNonNull(owns); Objects.requireNonNull(work);
        var result = new CompletableFuture<T>();
        if (!slots.tryAcquire()) { result.completeExceptionally(new RejectedExecutionException("owner queue full")); return result; }
        try {
            owner.execute(() -> {
                try {
                    if (result.isCancelled()) return;
                    if (!owns.getAsBoolean()) throw new IllegalStateException("owner mismatch");
                    result.complete(work.get());
                } catch (Throwable ex) { result.completeExceptionally(ex); }
                finally { slots.release(); }
            });
        } catch (RuntimeException ex) { slots.release(); result.completeExceptionally(ex); }
        return result;
    }
}
