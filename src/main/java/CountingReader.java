import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

// Counts are static because the stress test reports them for all readers opened by all workers.
class CountingReader extends BufferedReader {

    private static final AtomicInteger OPENED = new AtomicInteger();
    private static final AtomicInteger CLOSED = new AtomicInteger();

    CountingReader(Path manifest) throws IOException {
        super(new FileReader(manifest.toFile()));
        OPENED.incrementAndGet();
    }

    @Override
    public void close() throws IOException {
        CLOSED.incrementAndGet();
        super.close();
    }

    static void resetCounts() {
        OPENED.set(0);
        CLOSED.set(0);
    }

    static int openedCount() {
        return OPENED.get();
    }

    static int closedCount() {
        return CLOSED.get();
    }
}
