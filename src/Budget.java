import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.function.LongSupplier;

final class Budget {
    private final LongSupplier clock;
    private final long start, limit;

    Budget(Duration span) { this(span, System::nanoTime); }
    Budget(Duration span, LongSupplier clock) {
        if (span.isNegative()) throw new IllegalArgumentException("negative duration");
        limit = span.toNanos();
        this.clock = clock;
        start = clock.getAsLong();
    }
    long left() { return Math.max(0L, limit - (clock.getAsLong() - start)); }
    boolean acquire(Lock lock) throws InterruptedException {
        return lock.tryLock(left(), TimeUnit.NANOSECONDS);
    }
}
