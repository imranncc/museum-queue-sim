import java.util.concurrent.*;

class Interrupts extends Admission {
    static void interrupted(Future<?> task) throws Exception {
        try {
            get(task);
            throw new AssertionError("lost interruption");
        } catch (ExecutionException e) { ok(e.getCause() instanceof InterruptedException); }
    }

    public static void main(String[] args) throws Exception {
        var d = new Dome(1);
        var latch = new CountDownLatch(1);
        var seated = new CountDownLatch(1);
        var active = new FutureTask<>(() -> Visit.run(d, WAIT, () -> {
            seated.countDown();
            latch.await();
        }));
        var holder = Thread.startVirtualThread(active);
        ok(seated.await(2, TimeUnit.SECONDS));
        var pending = new FutureTask<>(() -> Visit.run(d, WAIT, () -> { throw new AssertionError(); }));
        var waiter = Thread.startVirtualThread(pending);
        ok(d.queued(1));
        waiter.interrupt();
        interrupted(pending);
        ok(d.rows().size() == 2);
        var next = start(() -> Visit.run(d, WAIT, () -> {}));
        ok(d.queued(1));
        holder.interrupt();
        interrupted(active);
        ok(get(next) == Dome.Outcome.ADMITTED);
        try {
            Visit.run(d, WAIT, () -> { throw new ArithmeticException(); });
            throw new AssertionError("lost fault");
        } catch (ArithmeticException expected) {
            ok(d.rows().getLast().inside() == 0);
        }
        ok(d.drain(WAIT, false) == Dome.Drain.EMPTY);
        ok(Visit.run(d, WAIT, () -> { throw new AssertionError(); }) == Dome.Outcome.SEALED);
        ok(d.rows().size() == 8);
    }
}
