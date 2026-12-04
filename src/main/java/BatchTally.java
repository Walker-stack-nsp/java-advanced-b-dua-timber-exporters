import java.nio.file.Path;

/**
 * Dua Timber Exporters: daily manifest tally. Entry point only: the work is done by
 * CommandRunner (run, generate, stress) and TallyJob (the tally itself).
 */
public class BatchTally {

    private static final String DATA_FOLDER = "data";

    public static void main(String[] args) throws Exception {
        ManifestFolder folder = new ManifestFolder(Path.of(DATA_FOLDER));
        CommandRunner runner = new CommandRunner(folder, System.out);
        ExitCode exitCode = runner.run(args);
        if (exitCode != ExitCode.OK) {
            System.exit(exitCode.code());
        }
    }
}
