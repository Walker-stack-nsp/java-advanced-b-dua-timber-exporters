import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Dua Timber Exporters: daily manifest tally. Reads the port's manifests, one per vessel,
 * totals the weight loaded on each vessel and flags every container over its legal limit
 * before the ship sails. Commands: run (default), generate, stress.
 */
public class BatchTally {

    static final String MANIFEST_PATTERN = "*.log";

    private static final String DATA_FOLDER = "data";
    private static final String RUN_COMMAND = "run";
    private static final String GENERATE_COMMAND = "generate";
    private static final String STRESS_COMMAND = "stress";
    // 0 = clean, 1 = crashed (the JVM's own code), 2 = some records rejected, 3 = unknown command.
    private static final int EXIT_OK = 0;
    private static final int EXIT_RECORDS_REJECTED = 2;
    private static final int EXIT_UNKNOWN_COMMAND = 3;
    private static final int RUN_THREADS = 8;
    private static final int DEFAULT_STRESS_RUNS = 200;
    private static final int DEFAULT_STRESS_THREADS = 16;

    private final Path dataFolder;

    BatchTally(Path dataFolder) {
        this.dataFolder = dataFolder;
    }

    public static void main(String[] args) throws Exception {
        int exitCode = runCommand(args, Path.of(DATA_FOLDER), System.out);
        if (exitCode != EXIT_OK) {
            System.exit(exitCode);
        }
    }

    static int runCommand(String[] args, Path dataFolder, PrintStream out) throws Exception {
        String command = args.length > 0 ? args[0] : RUN_COMMAND;
        out.println("Running " + command + " ...");
        switch (command) {
            case RUN_COMMAND -> {
                return runTally(dataFolder, out);
            }
            case GENERATE_COMMAND -> new DataGenerator(dataFolder, out).generate();
            case STRESS_COMMAND -> new StressTest(dataFolder, out).run(
                    numberArgument(args, 1, DEFAULT_STRESS_RUNS),
                    numberArgument(args, 2, DEFAULT_STRESS_THREADS));
            default -> {
                out.println("Unknown command: " + command + ". Use run, generate or stress.");
                return EXIT_UNKNOWN_COMMAND;
            }
        }
        return EXIT_OK;
    }

    private static int runTally(Path dataFolder, PrintStream out) throws Exception {
        Tally tally = new BatchTally(dataFolder).tally(RUN_THREADS);
        new TallyReport(out).print(tally);
        return tally.rejectedRecords().isEmpty() ? EXIT_OK : EXIT_RECORDS_REJECTED;
    }

    Tally tally(int threads) throws IOException, InterruptedException, ExecutionException {
        Tally result = new Tally();
        try (ExecutorService executor = Executors.newFixedThreadPool(threads)) {
            List<Future<Tally>> fileTallies = new ArrayList<>();
            for (Path manifest : listManifests()) {
                fileTallies.add(executor.submit(() -> processFile(manifest)));
            }
            for (Future<Tally> fileTally : fileTallies) {
                result.merge(fileTally.get());
            }
        }
        return result;
    }

    Tally processFile(Path manifest) {
        Tally fileTally = new Tally();
        try (BufferedReader reader = new ManifestReader(manifest)) {
            int lineNumber = 0;
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                addLine(fileTally, manifest.getFileName() + " line " + lineNumber, line);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read manifest " + manifest, e);
        }
        return fileTally;
    }

    private void addLine(Tally fileTally, String location, String line) {
        ManifestRecord record;
        try {
            record = ManifestRecord.parse(line);
        } catch (IllegalArgumentException e) {
            fileTally.addRejected(location + ": " + e.getMessage());
            return;
        }
        fileTally.addWeight(record.vessel(), record.weightKg());
        if (record.isOverweight()) {
            fileTally.addOverweight(record.overweightWarning());
        }
    }

    private List<Path> listManifests() throws IOException {
        List<Path> manifests = new ArrayList<>();
        try (DirectoryStream<Path> found = Files.newDirectoryStream(dataFolder, MANIFEST_PATTERN)) {
            for (Path manifest : found) {
                manifests.add(manifest);
            }
        }
        manifests.sort(Comparator.naturalOrder());
        return manifests;
    }

    private static int numberArgument(String[] args, int position, int defaultValue) {
        return args.length > position ? Integer.parseInt(args[position]) : defaultValue;
    }
}
