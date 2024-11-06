import java.util.concurrent.*;
import java.util.concurrent.locks.ReentrantLock;

class Coordinators extends Admission {
    public static void main(String[] args) throws Exception {
        interruptedDrain();
        supersededDrain();
    }

    static void interruptedDrain() throws Exception {
        var d = new Dome(1);
        var holder = d.enter(WAIT).pass();
        var guest = start(() -> d.enter(WAIT));
        ok(d.queued(1));
        var task = new FutureTask<>(() -> d.drain(WAIT, false));
        var observer = Thread.startVirtualThread(task);
        // A sealed guest proves close happened while the holder is still inside.
        ok(get(guest).outcome() == Dome.Outcome.SEALED);
        observer.interrupt();
        Interrupts.interrupted(task);
        ok(d.enter(NOW).outcome() == Dome.Outcome.SEALED);
        ok(d.rows().getLast().phase() == Projection.Phase.DRAINING);
        d.leave(holder);
        ok(d.reopen(WAIT));
        ok(d.drain(WAIT, true) == Dome.Drain.EMPTY);
        ok(Replay.verify(1, d.rows()).equals(new Replay.Stats(2, 1, 1)));
    }

    static void supersededDrain() throws Exception {
        var lock = new ReentrantLock(true);
        var d = new Dome(1, lock);
        var holder = d.enter(WAIT).pass();
        var waiting = start(() -> d.enter(WAIT));
        ok(d.queued(1));
        var old = start(() -> d.drain(WAIT, false));
        ok(get(waiting).outcome() == Dome.Outcome.SEALED);
        Projection.Pass fresh;
        lock.lockInterruptibly();
        try {
            // A competing coordinator sees BUSY without changing the phase.
            ok(get(start(() -> d.drain(NOW, true))) == Dome.Drain.BUSY);
            d.leave(holder);
            ok(d.reopen(NOW));
            fresh = d.enter(NOW).pass();
        } finally { lock.unlock(); }
        ok(get(old) == Dome.Drain.SUPERSEDED);
        ok(d.rows().getLast().inside() == 1);
        d.leave(fresh);
        ok(d.drain(WAIT, true) == Dome.Drain.EMPTY);
        ok(Replay.verify(1, d.rows()).equals(new Replay.Stats(2, 2, 1)));
    }
}
