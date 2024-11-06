import java.util.concurrent.*;

class Shutdown extends Admission {
    public static void main(String[] args) throws Exception {
        var d = new Dome(1);
        var crew = new Crew(d);
        var release = new CountDownLatch(1);
        var seated = new CountDownLatch(1);
        var hit = new CountDownLatch(1);
        var stuck = crew.submit(WAIT, () -> {
            seated.countDown();
            while (release.getCount() != 0) {
                try { release.await(); }
                catch (InterruptedException e) { hit.countDown(); }
            }
        });
        ok(seated.await(2, TimeUnit.SECONDS));
        var waiting = crew.submit(WAIT, () -> { throw new AssertionError(); });
        ok(d.queued(1));
        try {
            ok(crew.shutdown(java.time.Duration.ofMillis(100)) == Crew.Status.PENDING);
            ok(hit.await(1, TimeUnit.SECONDS));
            ok(!stuck.isDone() && d.rows().getLast().inside() == 1);
            rejects(RejectedExecutionException.class, () -> crew.submit(WAIT, () -> {}));
        } finally { release.countDown(); }
        ok(get(stuck) == Dome.Outcome.ADMITTED);
        try { ok(get(waiting) == Dome.Outcome.SEALED); }
        catch (ExecutionException e) { ok(e.getCause() instanceof InterruptedException); }
        ok(crew.shutdown(WAIT) == Crew.Status.FINISHED);
        ok(crew.shutdown(NOW) == Crew.Status.FINISHED);
        ok(d.rows().size() == 4 && d.rows().getLast().inside() == 0);
    }
}
