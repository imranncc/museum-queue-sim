import java.util.*;
import java.util.concurrent.*;

class QueueClosure extends Admission {
    public static void main(String[] args) throws Exception {
        for (boolean terminal : new boolean[]{false, true}) {
            var d = new Dome(2);
            var a = d.enter(WAIT).pass();
            var b = d.enter(WAIT).pass();
            var jobs = new ArrayList<FutureTask<Dome.Result>>();
            var threads = new ArrayList<Thread>();
            for (int i = 0; i < 24; i++) {
                var job = new FutureTask<>(() -> d.enter(WAIT));
                jobs.add(job);
                threads.add(Thread.startVirtualThread(job));
            }
            ok(d.queued(24));
            for (int i = 0; i < 8; i++) threads.get(i).interrupt();
            for (int i = 0; i < 8; i++) Interrupts.interrupted(jobs.get(i));
            ok(d.queued(16));
            ok(d.drain(java.time.Duration.ofMillis(50), terminal) == Dome.Drain.PENDING);
            var limit = new Budget(java.time.Duration.ofSeconds(2));
            for (int i = 8; i < 24; i++) {
                var result = jobs.get(i).get(limit.left(), TimeUnit.NANOSECONDS);
                ok(result.outcome() == Dome.Outcome.SEALED && result.pass() == null);
            }
            // No return can accidentally wake a visitor before this checkpoint.
            ok(d.rows().size() == 4 && d.rows().getLast().inside() == 2);
            d.leave(a);
            ok(d.drain(NOW, terminal) == Dome.Drain.PENDING);
            d.leave(b);
            ok(d.drain(WAIT, true) == Dome.Drain.EMPTY);
            ok(Replay.verify(2, d.rows()).equals(new Replay.Stats(1, 2, 2)));
            System.out.println("terminal=" + terminal + " cancelled=8 sealed=16 held=2");
        }
    }
}
