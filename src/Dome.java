import java.time.Duration;
import java.util.List;
import java.util.concurrent.locks.*;

final class Dome {
    enum Outcome { ADMITTED, SEALED, TIMEOUT }
    record Result(Outcome outcome, Projection.Pass pass) {}
    private final Projection state;
    private final ReentrantLock lock;
    private final Condition changed;
    private final Condition queue;
    private int waiting;

    Dome(int capacity) { this(capacity, new ReentrantLock(true)); }

    // Package-local fixture seam for ordering lock handoffs without sleeps.
    Dome(int capacity, ReentrantLock lock) {
        this.lock = lock;
        state = new Projection(capacity);
        changed = lock.newCondition();
        queue = lock.newCondition();
    }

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

    // A timeout before acquiring the lock changes nothing. Once sealed,
    // cancellation or timeout of the observer never undoes the transition.
    enum Drain { BUSY, PENDING, EMPTY, SUPERSEDED }
    Drain drain(Duration span, boolean terminal) throws InterruptedException {
        var b = new Budget(span);
        if (!b.acquire(lock)) return Drain.BUSY;
        try {
            int closing = state.round();
            if (terminal) state.stop();
            else state.close();
            changed.signalAll();
            while (state.round() == closing && !state.empty()) {
                if (b.left() == 0) return Drain.PENDING;
                changed.awaitNanos(b.left());
            }
            return state.round() == closing ? Drain.EMPTY : Drain.SUPERSEDED;
        } finally { lock.unlock(); }
    }

    // A private booking ends one show and starts the next in a single turn.
    boolean exchange(Projection.Pass last, Duration span) throws InterruptedException {
        var b = new Budget(span);
        if (!b.acquire(lock)) return false;
        try {
            state.exchange(last);
            changed.signalAll();
            return true;
        } finally { lock.unlock(); }
    }

    boolean sealForShutdown(Budget budget) throws InterruptedException {
        if (!budget.acquire(lock)) return false;
        try {
            state.stop();
            changed.signalAll();
            return true;
        } finally { lock.unlock(); }
    }

    boolean reopen(Duration span) throws InterruptedException {
        var b = new Budget(span);
        if (!b.acquire(lock)) return false;
        try {
            state.reopen();
            changed.signalAll();
            return true;
        } finally { lock.unlock(); }
    }

    List<Projection.Row> rows() {
        lock.lock();
        try { return state.rows(); }
        finally { lock.unlock(); }
    }
}
