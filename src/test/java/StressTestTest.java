import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class StressTestTest {

    @Test
    void reportsEveryRunCorrectAndEveryReaderClosedOnCleanData() throws Exception {
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(captured, true);

        new StressTest(new ManifestFolder(Path.of("data")), out).run(2, 4);

        assertEquals("--- 2 runs on 4 threads: 0 wrong, 0 with a crashed worker, 2 correct\n"
                + "--- log readers opened: 300, closed: 300\n",
                captured.toString().replace("\r\n", "\n"));
    }
}
