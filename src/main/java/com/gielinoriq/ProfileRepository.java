package com.gielinoriq;

import java.io.IOException;
import java.util.concurrent.*;

/** Serializes filesystem operations on RuneLite's background executor, not the game/Swing thread. */
final class ProfileRepository {
    private final AccountStore store;
    private final Executor executor;
    private CompletableFuture<Void> tail=CompletableFuture.completedFuture(null);
    ProfileRepository(AccountStore store,Executor executor) { this.store=store; this.executor=executor; }
    synchronized CompletableFuture<AccountStore.Saved> load(long account) {
        CompletableFuture<AccountStore.Saved> task=tail.thenApplyAsync(ignored -> {
            try { return store.load(account); }
            catch(IOException e) { throw new CompletionException(e); }
        },executor);
        tail=task.handle((value,error)->null);
        return task;
    }
    synchronized CompletableFuture<Void> save(long account,AccountStore.Saved snapshot) {
        CompletableFuture<Void> task=tail.thenRunAsync(() -> {
            try { store.save(account,snapshot); }
            catch(IOException e) { throw new CompletionException(e); }
        },executor);
        tail=task.handle((value,error)->null);
        return task;
    }
}
