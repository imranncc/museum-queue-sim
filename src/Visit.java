import java.time.Duration;

final class Visit {
    interface Scene { void play() throws InterruptedException; }

    static Dome.Outcome run(Dome dome, Duration limit, Scene scene) throws InterruptedException {
        var result = dome.enter(limit);
        if (result.outcome() == Dome.Outcome.ADMITTED) {
            try { scene.play(); }
            finally { dome.leave(result.pass()); }
        }
        return result.outcome();
    }
}
