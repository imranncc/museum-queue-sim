import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

class Deadline extends Check {
    public static void main(String[] args) throws Exception {
        var clock = new AtomicLong(Long.MAX_VALUE - 3);
        var b = new Budget(Duration.ofNanos(10), clock::get);
        clock.addAndGet(6);
        ok(b.left() == 4);
        clock.addAndGet(7);
        ok(b.left() == 0);
        rejects(IllegalArgumentException.class, () -> new Budget(Duration.ofSeconds(-1)));
        var lock = new ReentrantLock();
        lock.lock();
        try { ok(!get(start(() -> b.acquire(lock)))); }
        finally { lock.unlock(); }
    }
}
