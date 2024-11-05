class Ownership extends Check {
    public static void main(String[] args) {
        rejects(IllegalArgumentException.class, () -> new Projection(0));
        var p = new Projection(1);
        var pass = p.take();
        var foreign = new Projection(1).take();
        rejects(IllegalArgumentException.class, () -> p.give(foreign));
        rejects(IllegalStateException.class, p::take);
        p.close();
        p.close();
        rejects(IllegalStateException.class, p::reopen);
        p.give(pass);
        p.reopen();
        var second = p.take();
        rejects(IllegalArgumentException.class, () -> p.give(pass));
        p.stop();
        p.stop();
        p.give(second);
        rejects(IllegalStateException.class, p::reopen);
        ok(p.empty() && p.rows().size() == 8 && second.id == 2);
    }
}
