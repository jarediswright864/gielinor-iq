package com.gielinoriq;

import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/** Latest-snapshot mailbox. At most one scheduled drain and one pending update are retained. */
final class LatestUiUpdate {
    private final Executor executor;
    private final AtomicReference<Runnable> pending=new AtomicReference<>();
    private final AtomicBoolean scheduled=new AtomicBoolean();
    LatestUiUpdate(Executor executor) { this.executor=Objects.requireNonNull(executor); }
    void offer(Runnable update) {
        pending.set(Objects.requireNonNull(update));
        schedule();
    }
    void clear() { pending.set(null); }
    private void schedule() {
        if(scheduled.compareAndSet(false,true)) executor.execute(this::drain);
    }
    private void drain() {
        try {
            Runnable next=pending.getAndSet(null);
            if(next!=null) next.run();
        } finally {
            scheduled.set(false);
            if(pending.get()!=null) schedule();
        }
    }
}
