package com.xlxyvergil.xlverswarframe.workbench;

import java.util.function.*;

/** Server-thread two-cell transaction. Cells are plain storage, never Slot callbacks or external handlers. */
final class BenchExchange<T> {
    record Cell<T>(Supplier<T> get, Consumer<T> set) {}
    private final BiPredicate<T,T> same;
    private final UnaryOperator<T> copy;
    private boolean closed;

    BenchExchange(BiPredicate<T,T> same, UnaryOperator<T> copy) {
        this.same = same;
        this.copy = copy;
    }
    boolean closed() { return closed; }
    void close(Runnable release) {
        if (closed) return;
        closed = true;
        release.run();
    }
    boolean fresh(long token, long supplied, int state, int suppliedState) {
        return !closed && token == supplied && state == suppliedState;
    }
    final class Plan {
        private final Cell<T> a, b;
        private final T oldA, oldB;
        final T beforeA, beforeB;
        Plan(Cell<T> a, Cell<T> b) {
            this.a = a;
            this.b = b;
            oldA = a.get.get(); oldB = b.get.get();
            beforeA = copy.apply(oldA); beforeB = copy.apply(oldB);
        }
        boolean swap(BooleanSupplier valid) { return publish(oldB, oldA, valid); }
        // For card edits newA is the verified complete host, newB the displaced card.
        boolean publish(T newA, T newB, BooleanSupplier valid) {
            T expectedA = copy.apply(newA), expectedB = copy.apply(newB);
            if (closed || !valid.getAsBoolean() || !matches(beforeA, beforeB)) return false;
            boolean done = false;
            try {
                a.set.accept(newA);
                b.set.accept(newB);
                done = matches(expectedA, expectedB);
                return done;
            } finally {
                if (!done) {
                    a.set.accept(oldA);
                    b.set.accept(oldB);
                    if (!matches(beforeA, beforeB)) throw new IllegalStateException("Workbench rollback failed");
                }
            }
        }
        private boolean matches(T first, T second) {
            return same.test(a.get.get(), first) && same.test(b.get.get(), second);
        }
    }
}
