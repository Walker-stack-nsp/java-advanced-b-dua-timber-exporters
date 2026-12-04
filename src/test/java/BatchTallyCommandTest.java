import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BatchTallyCommandTest {

    private static final String[] NO_ARGUMENTS = {};

    @TempDir
    Path dataFolder;

    private final PrintStream ignoredOutput = new PrintStream(new ByteArrayOutputStream());

    @Test
    void exitsWithZeroWhenEveryRecordIsCounted() throws Exception {
        writeManifest("VESSEL_001,DUA001-01,EXPORT,20000\n");

        assertEquals(0, BatchTally.runCommand(NO_ARGUMENTS, dataFolder, ignoredOutput));
    }

    @Test
    void exitsWithTwoWhenARecordIsRejected() throws Exception {
        writeManifest("VESSEL_001,DUA001-01,TRANSHIPMENT,20000\n");

        assertEquals(2, BatchTally.runCommand(NO_ARGUMENTS, dataFolder, ignoredOutput));
    }

    @Test
    void anUnknownCommandIsAnErrorAndDoesNotRunTheTally() throws Exception {
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        String[] typo = {"stres"};

        int exitCode = BatchTally.runCommand(typo, dataFolder, new PrintStream(captured, true));

        assertEquals(3, exitCode);
        assertEquals("Running stres ...\nUnknown command: stres. Use run, generate or stress.\n",
                captured.toString().replace("\r\n", "\n"));
    }

    @Test
    void generateExitsWithZero() throws Exception {
        String[] generate = {"generate"};

        assertEquals(0, BatchTally.runCommand(generate, dataFolder, ignoredOutput));
    }

    private void writeManifest(String content) throws IOException {
        Files.writeString(dataFolder.resolve("VESSEL_001_manifest.log"), content);
    }
}
