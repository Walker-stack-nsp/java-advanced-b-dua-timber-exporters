import java.util.concurrent.atomic.AtomicInteger;

// Static because the stress test reports one total for the readers opened by all workers.
final class ReaderCounts {

    private static final AtomicInteger OPENED = new AtomicInteger();
    private static final AtomicInteger CLOSED = new AtomicInteger();

    private ReaderCounts() {
    }

    static void recordOpened() {
        OPENED.incrementAndGet();
    }

    static void recordClosed() {
        CLOSED.incrementAndGet();
    }

    static void reset() {
        OPENED.set(0);
        CLOSED.set(0);
    }

    static int opened() {
        return OPENED.get();
    }

    static int closed() {
        return CLOSED.get();
    }
}
