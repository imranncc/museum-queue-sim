import java.time.Duration;

class Admission extends Check {
    static final Duration WAIT = Duration.ofSeconds(4);
    static final Duration NOW = Duration.ZERO;

    public static void main(String[] args) throws Exception {
        var d = new Dome(1);
        var first = d.enter(NOW).pass();
        ok(d.enter(NOW).outcome() == Dome.Outcome.TIMEOUT);
        ok(d.enter(Duration.ofMillis(5)).outcome() == Dome.Outcome.TIMEOUT);
        var next = start(() -> d.enter(WAIT));
        ok(d.queued(1));
        d.leave(first);
        var ticket = get(next);
        ok(ticket.outcome() == Dome.Outcome.ADMITTED && ticket.pass().id == 2);
        d.leave(ticket.pass());
        ok(d.rows().size() == 5);
    }
}
