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

class TallyJobTest {

    private static final int RUNS_UNDER_LOAD = 50;
    private static final int SIXTEEN_THREADS = 16;

    @TempDir
    Path manifestFolder;

    @BeforeEach
    void resetReaderCounts() {
        ReaderCounts.reset();
    }

    @Test
    void closesTheLogReaderAfterReadingAFile() throws IOException {
        Path manifest = writeManifest("VESSEL_001_manifest.log",
                "VESSEL_001,DUA001-01,EXPORT,20000\n");

        new TallyJob(folder()).processFile(manifest);

        assertEquals(1, ReaderCounts.opened());
        assertEquals(1, ReaderCounts.closed());
    }

    @Test
    void rejectsALineWithABadWeightAndKeepsReadingTheFile() throws IOException {
        Path manifest = writeManifest("VESSEL_001_manifest.log",
                "VESSEL_001,DUA001-01,EXPORT,20000\n"
                + "VESSEL_001,DUA001-02,EXPORT,2O000\n"
                + "VESSEL_001,DUA001-03,DOMESTIC,5000\n");

        Tally fileTally = new TallyJob(folder()).processFile(manifest);

        assertEquals(25000L, fileTally.grandTotalKg());
        assertEquals(List.of("VESSEL_001_manifest.log line 2: weight is not a whole number: 2O000"),
                fileTally.rejectedRecords());
    }

    @Test
    void failsWithTheFileNameWhenAManifestCannotBeRead() {
        Path missing = manifestFolder.resolve("MISSING_manifest.log");

        UncheckedIOException failure = assertThrows(UncheckedIOException.class,
                () -> new TallyJob(folder()).processFile(missing));

        assertEquals("Could not read manifest " + missing, failure.getMessage());
    }

    @Test
    void combinesEveryManifestInTheFolderIntoOneTally() throws Exception {
        writeManifest("VESSEL_001_manifest.log", "VESSEL_001,DUA001-01,EXPORT,27000\n");
        writeManifest("VESSEL_002_manifest.log",
                "VESSEL_002,DUA002-01,DOMESTIC,5000\nVESSEL_002,DUA002-02,DOMESTIC,x\n");

        Tally tally = new TallyJob(folder()).tally(2);

        assertEquals(32000L, tally.grandTotalKg());
        assertEquals(1L, tally.overweightContainers());
        assertEquals(1, tally.rejectedRecords().size());
    }

    @Test
    void givesTheExpectedResultOnEveryRunWithSixteenThreads() throws Exception {
        Path dataFolder = Path.of("data");
        ExpectedResult expected = ExpectedResult.readFrom(new ManifestFolder(dataFolder));

        for (int run = 0; run < RUNS_UNDER_LOAD; run++) {
            Tally tally = new TallyJob(new ManifestFolder(dataFolder)).tally(SIXTEEN_THREADS);

            assertEquals(expected.grandTotalKg(), tally.grandTotalKg());
            assertEquals(expected.overweightContainers(), tally.overweightContainers());
            assertEquals(expected.overweightFlags(), tally.warnings().size());
        }
    }

    private ManifestFolder folder() {
        return new ManifestFolder(manifestFolder);
    }

    private Path writeManifest(String fileName, String content) throws IOException {
        return Files.writeString(manifestFolder.resolve(fileName), content);
    }
}
