import java.util.*;
import java.util.concurrent.*;

class Contention extends Admission {
    public static void main(String[] args) throws Exception {
        for (int seats : new int[]{1, 3, 7}) {
            var dome = new Dome(seats);
            for (int round = 1; round <= 4; round++) {
                if (round > 1) ok(dome.reopen(WAIT));
                var full = new CountDownLatch(seats);
                var go = new CountDownLatch(1);
                var jobs = new ArrayList<Future<Dome.Outcome>>();
                for (int i = 0; i < 48; i++) {
                    jobs.add(start(() -> Visit.run(dome, WAIT, () -> {
                        full.countDown();
                        go.await();
                    })));
                }
                try {
                    ok(full.await(2, TimeUnit.SECONDS));
                    ok(dome.queued(48 - seats));
                } finally { go.countDown(); }
                var budget = new Budget(WAIT);
                for (var job : jobs)
                    ok(job.get(budget.left(), TimeUnit.NANOSECONDS) == Dome.Outcome.ADMITTED);
                ok(dome.drain(WAIT, false) == Dome.Drain.EMPTY);
            }
            ok(dome.drain(WAIT, true) == Dome.Drain.EMPTY);
            var rows = dome.rows();
            var result = Replay.verify(seats, rows);
            ok(rows.size() == 393 && result.equals(new Replay.Stats(4, 192, seats)));
            System.out.println(result + " rows=" + rows.size());
        }
    }
}
