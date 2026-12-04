import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BatchTallyTest {

    private static final int RUNS_UNDER_LOAD = 50;
    private static final int SIXTEEN_THREADS = 16;

    @TempDir
    Path manifestFolder;

    @BeforeEach
    void resetReaderCounters() {
        BatchTally.READERS_OPENED.set(0);
        BatchTally.READERS_CLOSED.set(0);
    }

    @Test
    void closesTheLogReaderAfterReadingAFile() throws IOException {
        Path manifest = writeManifest("VESSEL_001,DUA001-01,EXPORT,20000\n");

        new BatchTally().processFile(manifest);

        assertEquals(1, BatchTally.READERS_OPENED.get());
        assertEquals(1, BatchTally.READERS_CLOSED.get());
    }

    @Test
    void rejectsALineWithABadWeightAndKeepsReadingTheFile() throws IOException {
        Path manifest = writeManifest("VESSEL_001,DUA001-01,EXPORT,20000\n"
                + "VESSEL_001,DUA001-02,EXPORT,2O000\n"
                + "VESSEL_001,DUA001-03,DOMESTIC,5000\n");

        Tally fileTally = new BatchTally().processFile(manifest);

        assertEquals(25000L, fileTally.grandTotalKg());
        assertEquals(List.of("VESSEL_001_manifest.log line 2: weight is not a whole number: 2O000"),
                fileTally.rejectedRecords());
    }

    @Test
    void failsWithTheFileNameWhenAManifestCannotBeRead() {
        Path missing = manifestFolder.resolve("MISSING_manifest.log");

        UncheckedIOException failure = assertThrows(UncheckedIOException.class,
                () -> new BatchTally().processFile(missing));

        assertEquals("Could not read manifest " + missing, failure.getMessage());
    }

    @Test
    void givesTheExpectedResultOnEveryRunWithSixteenThreads() throws Exception {
        String[] expected = Files.readString(Path.of("data", "EXPECTED.txt")).trim().split(",");

        for (int run = 0; run < RUNS_UNDER_LOAD; run++) {
            BatchTally job = new BatchTally();

            long grandTotalKg = job.tally(SIXTEEN_THREADS);

            assertEquals(Long.parseLong(expected[0]), grandTotalKg);
            assertEquals(Long.parseLong(expected[1]), job.result.overweightContainers());
            assertEquals(Integer.parseInt(expected[2]), job.result.warnings().size());
        }
    }

    private Path writeManifest(String content) throws IOException {
        return Files.writeString(manifestFolder.resolve("VESSEL_001_manifest.log"), content);
    }
}