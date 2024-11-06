import java.util.*;

final class Replay {
    record Stats(int rounds, long visits, int peak) {}

    static Stats verify(int seats, List<Projection.Row> rows) {
        if (seats < 1) throw new IllegalArgumentException("capacity");
        Set<Long> inside = new HashSet<>();
        int round = 0, index = 0, peak = 0;
        long issued = 0;
        boolean taking = false, stopped = false;
        for (var r : rows) {
            long id = r.id();
            boolean valid = switch (r.op()) {
                case OPEN -> {
                    boolean allowed = !taking && !stopped && inside.isEmpty() && id == 0;
                    round++;
                    taking = true;
                    yield allowed;
                }
                case CLOSE -> {
                    boolean allowed = taking && id == 0;
                    taking = false;
                    yield allowed;
                }
                case TAKE -> taking && id == ++issued && inside.add(id);
                case GIVE -> inside.remove(id);
                case STOP -> {
                    boolean allowed = round > 0 && !stopped && id == 0;
                    stopped = true;
                    taking = false;
                    yield allowed;
                }
            };
            var phase = stopped ? Projection.Phase.STOPPED : taking ? Projection.Phase.OPEN
                    : inside.isEmpty() ? Projection.Phase.CLOSED : Projection.Phase.DRAINING;
            index++;
            if (!valid || r.number() != index || r.phase() != phase || r.round() != round
                    || r.inside() != inside.size() || inside.size() > seats)
                throw new IllegalArgumentException("bad row " + index);
            peak = Math.max(peak, inside.size());
        }
        if (!stopped || !inside.isEmpty()) throw new IllegalArgumentException("unfinished");
        return new Stats(round, issued, peak);
    }
}
