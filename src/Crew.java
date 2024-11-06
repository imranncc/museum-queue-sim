import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.locks.ReentrantLock;

// Owns only threads submitted here. Cleanup joins actual workers, not cancelled futures.
final class Crew {
    private final Dome dome;
    private final ReentrantLock lock = new ReentrantLock();
    private final Set<Thread> running = new HashSet<>();
    private boolean stopping;

    Crew(Dome dome) { this.dome = dome; }

    Future<Dome.Outcome> submit(Duration limit, Visit.Scene scene) {
        lock.lock();
        try {
            if (stopping) throw new RejectedExecutionException();
            var job = new FutureTask<>(() -> Visit.run(dome, limit, scene));
            Thread t = Thread.ofVirtual().unstarted(() -> {
                try { job.run(); }
                finally {
                    lock.lock();
                    try { running.remove(Thread.currentThread()); }
                    finally { lock.unlock(); }
                }
            });
            running.add(t);
            try { t.start(); }
            catch (RuntimeException | Error e) { running.remove(t); throw e; }
            return job;
        } finally { lock.unlock(); }
    }

    enum Status { BUSY, PENDING, FINISHED }

    Status shutdown(Duration span) throws InterruptedException {
        var budget = new Budget(span);
        if (!budget.acquire(lock)) return Status.BUSY;
        List<Thread> workers;
        try {
            if (running.contains(Thread.currentThread()))
                throw new IllegalStateException("cannot join self");
            stopping = true;
            workers = List.copyOf(running);
        } finally { lock.unlock(); }
        if (!dome.sealForShutdown(budget)) return Status.PENDING;
        for (var thread : workers) thread.interrupt();
        for (var thread : workers) {
            if (thread.isAlive() && !thread.join(Duration.ofNanos(budget.left())))
                return Status.PENDING;
        }
        return dome.drain(Duration.ofNanos(budget.left()), true) == Dome.Drain.EMPTY
                ? Status.FINISHED : Status.PENDING;
    }
}
