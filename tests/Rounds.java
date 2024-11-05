class Rounds extends Admission {
    public static void main(String[] args) throws Exception {
        var d = new Dome(1);
        var holder = d.enter(WAIT).pass();
        var a = start(() -> d.enter(WAIT));
        var b = start(() -> d.enter(WAIT));
        ok(d.queued(2));
        ok(d.exchange(holder, WAIT));
        ok(get(a).outcome() == Dome.Outcome.SEALED);
        ok(get(b).outcome() == Dome.Outcome.SEALED);
        ok(d.rows().getLast().round() == 2);
        var active = d.enter(WAIT).pass();
        ok(d.drain(NOW, false) == Dome.Drain.PENDING);
        ok(d.enter(WAIT).outcome() == Dome.Outcome.SEALED);
        try {
            d.reopen(WAIT);
            throw new AssertionError("reopened occupied dome");
        } catch (IllegalStateException expected) {
            ok(d.rows().getLast().inside() == 1);
        }
        var drain = start(() -> d.drain(WAIT, false));
        d.leave(active);
        ok(get(drain) == Dome.Drain.EMPTY);
        ok(d.reopen(WAIT));
        ok(d.drain(WAIT, true) == Dome.Drain.EMPTY);
        try {
            d.reopen(WAIT);
            throw new AssertionError("reopened stopped dome");
        } catch (IllegalStateException expected) {
            ok(d.rows().getLast().round() == 3);
        }
        var p = new Projection(2);
        var x = p.take();
        p.take();
        rejects(IllegalStateException.class, () -> p.exchange(x));
        ok(p.full() && p.phase() == Projection.Phase.OPEN);
    }
}
