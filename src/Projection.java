import java.util.*;

final class Projection {
    enum Phase { OPEN, DRAINING, CLOSED, STOPPED }
    enum Op { OPEN, TAKE, GIVE, CLOSE, STOP }
    record Row(int number, int round, Op op, long id, int inside, Phase phase) {}
    // Deliberately use reference identity. Two domes can issue the same number.
    static final class Pass {
        final long id;
        private Pass(long id) { this.id = id; }
    }

    private final Set<Pass> live = new HashSet<>();
    private final List<Row> history = new ArrayList<>();
    private final int capacity;
    private long serial;
    private int round;
    private Phase phase = Phase.CLOSED;

    Projection(int capacity) {
        if (capacity < 1) throw new IllegalArgumentException("capacity");
        this.capacity = capacity;
        reopen();
    }

    int round() { return round; }
    Phase phase() { return phase; }
    boolean empty() { return live.isEmpty(); }
    boolean full() { return live.size() == capacity; }
    List<Row> rows() { return List.copyOf(history); }

    Pass take() {
        if (phase != Phase.OPEN || full()) throw new IllegalStateException("unavailable");
        serial = Math.incrementExact(serial);
        Pass pass = new Pass(serial);
        live.add(pass);
        record(Op.TAKE, pass.id);
        return pass;
    }

    void give(Pass pass) {
        if (!live.remove(pass)) throw new IllegalArgumentException("unknown pass");
        if (empty() && phase == Phase.DRAINING) phase = Phase.CLOSED;
        record(Op.GIVE, pass.id);
    }

    void exchange(Pass last) {
        if (phase != Phase.OPEN || live.size() != 1 || !live.contains(last)
                || round == Integer.MAX_VALUE) throw new IllegalStateException("not last");
        close();
        give(last);
        reopen();
    }

    void close() {
        if (phase != Phase.OPEN) return;
        phase = empty() ? Phase.CLOSED : Phase.DRAINING;
        record(Op.CLOSE, 0);
    }

    void reopen() {
        if (phase != Phase.CLOSED) throw new IllegalStateException("cannot reopen");
        round = Math.incrementExact(round);
        phase = Phase.OPEN;
        record(Op.OPEN, 0);
    }

    void stop() {
        if (phase == Phase.STOPPED) return;
        phase = Phase.STOPPED;
        record(Op.STOP, 0);
    }

    private void record(Op op, long id) {
        history.add(new Row(history.size()+1, round, op, id, live.size(), phase));
    }
}
