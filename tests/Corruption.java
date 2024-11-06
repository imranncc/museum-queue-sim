import java.util.*;

class Corruption extends Check {
    static void bad(List<Projection.Row> rows) {
        rejects(IllegalArgumentException.class, () -> Replay.verify(2, rows));
    }

    public static void main(String[] args) {
        var p = new Projection(2);
        var a = p.take();
        var b = p.take();
        p.close();
        p.give(b);
        p.give(a);
        p.reopen();
        var c = p.take();
        p.stop();
        p.give(c);
        var rows = p.rows();
        ok(Replay.verify(2, rows).equals(new Replay.Stats(2, 3, 2)));
        rejects(IllegalArgumentException.class, () -> Replay.verify(1, rows));
        for (int i = 0; i < rows.size(); i++) {
            bad(rows.subList(0, i));
            var r = rows.get(i);
            for (int field = 0; field < 6; field++) {
                var copy = new ArrayList<>(rows);
                copy.set(i, new Projection.Row(r.number() + (field == 0 ? 1 : 0),
                        r.round() + (field == 1 ? 1 : 0),
                        field == 2 ? (i == 0 ? Projection.Op.STOP : Projection.Op.OPEN) : r.op(),
                        field == 3 ? -1 : r.id(), r.inside() + (field == 4 ? 1 : 0),
                        field == 5 ? (i == 0 ? Projection.Phase.CLOSED : Projection.Phase.OPEN) : r.phase()));
                if (!copy.equals(rows)) bad(copy);
            }
        }
        var duplicate = new ArrayList<>(rows);
        duplicate.set(5, new Projection.Row(6, 1, Projection.Op.GIVE, b.id, 0, Projection.Phase.CLOSED));
        bad(duplicate);
    }
}
