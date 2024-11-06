import java.nio.file.*;

class Scenes extends Check {
    public static void main(String[] args) throws Exception {
        ok(MuseumQueueSim.show(MuseumQueueSim.Mode.TURNOVER).equals(Files.readString(Path.of("examples/turnover.txt"))));
        ok(MuseumQueueSim.show(MuseumQueueSim.Mode.BLACKOUT).contains("5 1 GIVE 2 0 OPEN\n6 1 STOP 0 0 STOPPED"));
        ok(MuseumQueueSim.show(MuseumQueueSim.Mode.JAM).contains("5 1 CLOSE 0 1 DRAINING\n6 1 STOP 0 1 STOPPED\n7 1 GIVE 2 0 STOPPED"));
    }
}
