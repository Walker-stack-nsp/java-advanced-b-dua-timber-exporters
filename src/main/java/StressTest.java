import java.io.IOException;
import java.io.PrintStream;
import java.util.concurrent.ExecutionException;

class StressTest {

    private static final int MISMATCHES_SHOWN = 10;

    private final ManifestFolder folder;
    private final PrintStream out;
    private int wrongRuns;
    private int crashedRuns;
    private int shownMismatches;

    StressTest(ManifestFolder folder, PrintStream out) {
        this.folder = folder;
        this.out = out;
    }

    void run(int runs, int threads) throws IOException {
        ExpectedResult expected = ExpectedResult.readFrom(folder);
        ReaderCounts.reset();
        for (int runNumber = 0; runNumber < runs; runNumber++) {
            checkRun(runNumber, threads, expected);
        }
        out.println("--- " + runs + " runs on " + threads + " threads: " + wrongRuns + " wrong, "
                + crashedRuns + " with a crashed worker, " + (runs - wrongRuns) + " correct");
        out.println("--- log readers opened: " + ReaderCounts.opened()
                + ", closed: " + ReaderCounts.closed());
    }

    private void checkRun(int runNumber, int threads, ExpectedResult expected) {
        try {
            Tally tally = new TallyJob(folder).tally(threads);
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
