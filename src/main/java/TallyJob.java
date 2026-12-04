import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * The tally itself: reads every manifest in parallel, one private Tally per file, then merges them.
 */
class TallyJob {

    private final ManifestFolder folder;

    TallyJob(ManifestFolder folder) {
        this.folder = folder;
    }

    Tally tally(int threads) throws IOException, InterruptedException, ExecutionException {
        Tally result = new Tally();
        try (ExecutorService executor = Executors.newFixedThreadPool(threads)) {
            List<Future<Tally>> fileTallies = new ArrayList<>();
            for (Path manifest : folder.listManifests()) {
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
}
