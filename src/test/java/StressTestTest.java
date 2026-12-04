import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StressTestTest {

    private static final int RUNS = 2;
    private static final int THREADS = 4;

    @TempDir
    Path dataFolder;

    private final ByteArrayOutputStream captured = new ByteArrayOutputStream();

    @Test
    void reportsEveryRunCorrectOnCleanData() throws Exception {
        TestData.generateInto(dataFolder);

        new StressTest(new ManifestFolder(dataFolder), new PrintStream(captured, true))
                .run(RUNS, THREADS);

        assertTrue(captured.toString().contains("0 wrong"));
        assertTrue(captured.toString().contains(RUNS + " correct"));
    }

    @Test
    void closesEveryReaderItOpens() throws Exception {
        TestData.generateInto(dataFolder);
        int manifestCount = new ManifestFolder(dataFolder).listManifests().size();

        new StressTest(new ManifestFolder(dataFolder), new PrintStream(captured, true))
                .run(RUNS, THREADS);

        assertEquals(RUNS * manifestCount, ReaderCounts.opened());
        assertEquals(ReaderCounts.opened(), ReaderCounts.closed());
    }
}
