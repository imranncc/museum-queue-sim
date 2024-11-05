import java.util.concurrent.*;

class Check {
    static void ok(boolean condition) {
        if (!condition) throw new AssertionError("contract violation");
    }
    static void rejects(Class<? extends RuntimeException> type, Runnable action) {
        try { action.run(); }
        catch (RuntimeException e) {
            if (type.isInstance(e)) return;
            throw e;
        }
        throw new AssertionError("accepted invalid transition");
    }
    static <T> FutureTask<T> start(Callable<T> action) {
        var f = new FutureTask<T>(action);
        Thread.startVirtualThread(f);
        return f;
    }
    static <T> T get(Future<T> f) throws Exception { return f.get(3, TimeUnit.SECONDS); }
}
