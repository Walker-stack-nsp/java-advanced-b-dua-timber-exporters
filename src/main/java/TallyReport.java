import java.io.PrintStream;
import java.util.List;

class TallyReport {

    private static final int EXAMPLE_COUNT = 5;

    private final PrintStream out;

    TallyReport(PrintStream out) {
        this.out = out;
    }

    void print(Tally tally) {
        out.println(tally.vesselCount() + " vessels loaded, " + tally.grandTotalKg()
                + " kg in total.");
        out.println(tally.overweightContainers() + " containers over their legal limit,"
                + " for example:");
        printExamples(tally.warnings());
        if (!tally.rejectedRecords().isEmpty()) {
            out.println(tally.rejectedRecords().size()
                    + " records rejected and not counted, for example:");
            printExamples(tally.rejectedRecords());
        }
    }

    private void printExamples(List<String> lines) {
        lines.stream().limit(EXAMPLE_COUNT).forEach(line -> out.println("  " + line));
    }
}
