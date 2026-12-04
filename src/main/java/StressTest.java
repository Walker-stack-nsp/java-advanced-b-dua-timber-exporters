import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.concurrent.ExecutionException;

class StressTest {

    private static final int MISMATCHES_SHOWN = 10;

    private final Path dataFolder;
    private final PrintStream out;
    private int wrongRuns;
    private int crashedRuns;
    private int shownMismatches;

    StressTest(Path dataFolder, PrintStream out) {
        this.dataFolder = dataFolder;
        this.out = out;
    }

    void run(int runs, int threads) throws IOException {
        ExpectedResult expected = ExpectedResult.readFrom(dataFolder);
        CountingReader.resetCounts();
        for (int runNumber = 0; runNumber < runs; runNumber++) {
            checkRun(runNumber, threads, expected);
        }
        out.println("--- " + runs + " runs on " + threads + " threads: " + wrongRuns + " wrong, "
                + crashedRuns + " with a crashed worker, " + (runs - wrongRuns) + " correct");
        out.println("--- log readers opened: " + CountingReader.openedCount()
                + ", closed: " + CountingReader.closedCount());
    }

    private void checkRun(int runNumber, int threads, ExpectedResult expected) {
        try {
            Tally tally = new BatchTally(dataFolder).tally(threads);
            if (!expected.matches(tally)) {
                wrongRuns++;
                showMismatch("run " + runNumber + ": " + expected.describeDifference(tally));
            }
        } catch (IOException | ExecutionException e) {
            crashedRuns++;
            wrongRuns++;
            showMismatch("run " + runNumber + ": a worker thread crashed (" + e.getMessage() + ")");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Stress test was interrupted", e);
        }
    }

    private void showMismatch(String message) {
        if (shownMismatches < MISMATCHES_SHOWN) {
            out.println(message);
            shownMismatches++;
        }
    }
}
