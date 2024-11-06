import java.util.concurrent.*;

class CloseRace extends Admission {
    public static void main(String[] args) throws Exception {
        int admitted = 0;
        for (int i = 0; i < 64; i++) {
            var d = new Dome(1);
            var pass = d.enter(WAIT).pass();
            var guest = start(() -> Visit.run(d, WAIT, () -> {}));
            ok(d.queued(1));
            var gate = new CyclicBarrier(2);
            var closing = start(() -> {
                gate.await(2, TimeUnit.SECONDS);
                return d.drain(WAIT, false);
            });
            gate.await(2, TimeUnit.SECONDS);
            d.leave(pass);
            ok(get(closing) == Dome.Drain.EMPTY);
            var outcome = get(guest);
            ok(outcome != Dome.Outcome.TIMEOUT);
            boolean entered = outcome == Dome.Outcome.ADMITTED;
            if (entered) admitted++;
            ok(d.drain(WAIT, true) == Dome.Drain.EMPTY);
            var stats = Replay.verify(1, d.rows());
            ok(stats.visits() == (entered ? 2 : 1) && stats.peak() == 1);
        }
        System.out.println("admitted=" + admitted + " sealed=" + (64-admitted));
    }
}
