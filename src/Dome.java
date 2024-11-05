import java.time.Duration;
import java.util.List;
import java.util.concurrent.locks.*;

final class Dome {
    enum Outcome { ADMITTED, SEALED, TIMEOUT }
    record Result(Outcome outcome, Projection.Pass pass) {}
    private final Projection state;
    private final Lock lock = new ReentrantLock(true);
    private final Condition changed = lock.newCondition();
    private final Condition queue = lock.newCondition();
    private int waiting;

    Dome(int capacity) { state = new Projection(capacity); }

    Result enter(Duration span) throws InterruptedException {
        var b = new Budget(span);
        if (!b.acquire(lock)) return new Result(Outcome.TIMEOUT, null);
        try {
            int expected = state.round();
            while (state.phase() == Projection.Phase.OPEN && state.round() == expected) {
                if (!state.full()) return new Result(Outcome.ADMITTED, state.take());
                long left = b.left();
                if (left == 0) return new Result(Outcome.TIMEOUT, null);
                waiting++;
                queue.signalAll();
                try { changed.awaitNanos(left); }
                finally { waiting--; }
                if (Thread.interrupted()) throw new InterruptedException();
                if (b.left() == 0 && state.phase() == Projection.Phase.OPEN
                        && state.round() == expected) return new Result(Outcome.TIMEOUT, null);
            }
            return new Result(Outcome.SEALED, null);
        } finally { lock.unlock(); }
    }

    void leave(Projection.Pass pass) {
        lock.lock();
        try {
            state.give(pass);
            changed.signalAll();
        } finally { lock.unlock(); }
    }

    boolean queued(int target) throws InterruptedException {
        var b = new Budget(Duration.ofSeconds(2));
        if (!b.acquire(lock)) return false;
        try {
            while (waiting < target) {
                if (b.left() == 0) return false;
                queue.awaitNanos(b.left());
            }
            return true;
        } finally { lock.unlock(); }
    }

    List<Projection.Row> rows() {
        lock.lock();
        try { return state.rows(); }
        finally { lock.unlock(); }
    }
}
