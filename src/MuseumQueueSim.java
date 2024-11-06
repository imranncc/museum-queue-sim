import java.time.Duration;
import java.util.concurrent.*;

public final class MuseumQueueSim {
    enum Mode { TURNOVER, BLACKOUT, JAM }

    static String show(Mode mode) throws Exception {
        var d = new Dome(1);
        var time = Duration.ofSeconds(3);
        var crew = new Crew(d);
        var first = d.enter(time).pass();
        var release = new CountDownLatch(1);
        var seated = new CountDownLatch(1);
        try {
            var guest = crew.submit(time, () -> {
                seated.countDown();
                if (mode == Mode.BLACKOUT) throw new IllegalStateException("lamp");
                if (mode == Mode.JAM) release.await();
            });
            if (!d.queued(1)) throw new TimeoutException("queue");
            if (mode == Mode.TURNOVER) {
                if (!d.exchange(first, time) || guest.get(3, TimeUnit.SECONDS) != Dome.Outcome.SEALED)
                    throw new AssertionError("stale waiter");
                if (Visit.run(d, time, () -> {}) != Dome.Outcome.ADMITTED)
                    throw new AssertionError("new round");
            } else {
                d.leave(first);
                if (mode == Mode.JAM) {
                    if (!seated.await(2, TimeUnit.SECONDS)) throw new TimeoutException("holder");
                    if (d.drain(Duration.ofMillis(20), false) != Dome.Drain.PENDING)
                        throw new AssertionError("lost holder");
                } else {
                    try {
                        guest.get(3, TimeUnit.SECONDS);
                        throw new AssertionError("missing fault");
                    } catch (ExecutionException e) {
                        if (!(e.getCause() instanceof IllegalStateException ex)
                                || !"lamp".equals(ex.getMessage())) throw e;
                    }
                }
            }
            if (crew.shutdown(time) != Crew.Status.FINISHED) throw new TimeoutException("stop");
            if (mode == Mode.JAM) {
                try {
                    guest.get(3, TimeUnit.SECONDS);
                    throw new AssertionError("missing interrupt");
                } catch (ExecutionException e) {
                    if (!(e.getCause() instanceof InterruptedException)) throw e;
                }
            }
            var rows = d.rows();
            var stats = Replay.verify(1, rows);
            var out = new StringBuilder();
            for (var r : rows)
                out.append(r.number()+" "+r.round()+" "+r.op()+" "+r.id()+" "+r.inside()+" "+r.phase()+"\n");
            return out + mode.name() + " " + stats + "\n";
        } finally {
            release.countDown();
            crew.shutdown(time);
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("TURNOVER | BLACKOUT | JAM");
        System.out.print(show(Mode.valueOf(args[0])));
    }
}
