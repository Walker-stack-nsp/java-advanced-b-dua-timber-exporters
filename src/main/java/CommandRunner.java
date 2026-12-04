import java.io.PrintStream;

class CommandRunner {

    private static final String RUN_COMMAND = "run";
    private static final String GENERATE_COMMAND = "generate";
    private static final String STRESS_COMMAND = "stress";
    private static final int RUN_THREADS = 8;
    private static final int DEFAULT_STRESS_RUNS = 200;
    private static final int DEFAULT_STRESS_THREADS = 16;

    private final ManifestFolder folder;
    private final PrintStream out;

    CommandRunner(ManifestFolder folder, PrintStream out) {
        this.folder = folder;
        this.out = out;
    }

    ExitCode run(String[] args) throws Exception {
        String command = args.length > 0 ? args[0] : RUN_COMMAND;
        out.println("Running " + command + " ...");
        return switch (command) {
            case RUN_COMMAND -> runTally();
            case GENERATE_COMMAND -> generate();
            case STRESS_COMMAND -> stress(args);
            default -> rejectUnknown(command);
        };
    }

    private ExitCode runTally() throws Exception {
        Tally tally = new TallyJob(folder).tally(RUN_THREADS);
        new TallyReport(out).print(tally);
        return tally.rejectedRecords().isEmpty() ? ExitCode.OK : ExitCode.RECORDS_REJECTED;
    }

    private ExitCode generate() throws Exception {
        new DataGenerator(folder, out).generate();
        return ExitCode.OK;
    }

    private ExitCode stress(String[] args) throws Exception {
        int runs;
        int threads;
        try {
            runs = positiveNumberArgument(args, 1, DEFAULT_STRESS_RUNS);
            threads = positiveNumberArgument(args, 2, DEFAULT_STRESS_THREADS);
        } catch (IllegalArgumentException e) {
            out.println("Invalid stress argument: " + e.getMessage()
                    + ". Usage: stress [runs] [threads]");
            return ExitCode.USAGE_ERROR;
        }
        new StressTest(folder, out).run(runs, threads);
        return ExitCode.OK;
    }

    private ExitCode rejectUnknown(String command) {
        out.println("Unknown command: " + command + ". Use run, generate or stress.");
        return ExitCode.USAGE_ERROR;
    }

    private int positiveNumberArgument(String[] args, int position, int defaultValue) {
        if (args.length <= position) {
            return defaultValue;
        }
        String text = args[position];
        try {
            int number = Integer.parseInt(text);
            if (number < 1) {
                throw new IllegalArgumentException("must be 1 or more: " + text);
            }
            return number;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("not a whole number: " + text, e);
        }
    }
}
