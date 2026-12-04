import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CommandRunnerTest {

    private static final String[] NO_ARGUMENTS = {};

    @TempDir
    Path dataFolder;

    private final PrintStream ignoredOutput = new PrintStream(new ByteArrayOutputStream());

    private CommandRunner runner(PrintStream out) {
        return new CommandRunner(new ManifestFolder(dataFolder), out);
    }

    @Test
    void exitsWithZeroWhenEveryRecordIsCounted() throws Exception {
        writeManifest("VESSEL_001,DUA001-01,EXPORT,20000\n");

        assertEquals(ExitCode.OK, runner(ignoredOutput).run(NO_ARGUMENTS));
    }

    @Test
    void exitsWithTwoWhenARecordIsRejected() throws Exception {
        writeManifest("VESSEL_001,DUA001-01,TRANSHIPMENT,20000\n");

        assertEquals(ExitCode.RECORDS_REJECTED, runner(ignoredOutput).run(NO_ARGUMENTS));
    }

    @Test
    void anUnknownCommandIsAnErrorAndDoesNotRunTheTally() throws Exception {
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        String[] typo = {"stres"};

        ExitCode exitCode = runner(new PrintStream(captured, true)).run(typo);

        assertEquals(ExitCode.USAGE_ERROR, exitCode);
        assertEquals("Running stres ...\nUnknown command: stres. Use run, generate or stress.\n",
                captured.toString().replace("\r\n", "\n"));
    }

    @Test
    void aStressArgumentThatIsNotANumberIsAUsageErrorWithoutAStackTrace() throws Exception {
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        String[] badArgument = {"stress", "abc"};

        ExitCode exitCode = runner(new PrintStream(captured, true)).run(badArgument);

        assertEquals(ExitCode.USAGE_ERROR, exitCode);
        assertEquals("Running stress ...\nInvalid stress argument: not a whole number: abc."
                + " Usage: stress [runs] [threads]\n", captured.toString().replace("\r\n", "\n"));
    }

    @Test
    void aStressArgumentOfZeroIsAUsageError() throws Exception {
        String[] zeroThreads = {"stress", "10", "0"};

        assertEquals(ExitCode.USAGE_ERROR, runner(ignoredOutput).run(zeroThreads));
    }

    @Test
    void generateExitsWithZero() throws Exception {
        String[] generate = {"generate"};

        assertEquals(ExitCode.OK, runner(ignoredOutput).run(generate));
    }

    private void writeManifest(String content) throws IOException {
        Files.writeString(dataFolder.resolve("VESSEL_001_manifest.log"), content);
    }
}
