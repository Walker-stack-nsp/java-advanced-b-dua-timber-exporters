import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BatchTallyTest {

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
    void closesTheLogReaderEvenWhenALineCannotBeParsed() throws IOException {
        Path manifest = writeManifest("VESSEL_001,DUA001-01,EXPORT,2O000\n");

        assertThrows(NumberFormatException.class, () -> new BatchTally().processFile(manifest));

        assertEquals(1, BatchTally.READERS_CLOSED.get());
    }

    private Path writeManifest(String content) throws IOException {
        return Files.writeString(manifestFolder.resolve("VESSEL_001_manifest.log"), content);
    }
}