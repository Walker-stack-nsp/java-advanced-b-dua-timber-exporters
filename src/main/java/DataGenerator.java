import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

// The limits are repeated here on purpose: the expected answer must not use the code it checks.
class DataGenerator {

    private static final long SEED = 42;
    private static final int VESSEL_COUNT = 150;
    private static final int CONTAINERS_PER_VESSEL = 60;
    private static final long MINIMUM_WEIGHT_KG = 16000;
    private static final int WEIGHT_SPREAD_KG = 10600;
    private static final long EXPORT_LIMIT_KG = 26000;
    private static final long DOMESTIC_LIMIT_KG = 28000;

    private final Path dataFolder;
    private final PrintStream out;
    private final Random random = new Random(SEED);
    private final Set<String> overweightFlags = new HashSet<>();
    private long grandTotalKg;
    private long overweightContainers;

    DataGenerator(Path dataFolder, PrintStream out) {
        this.dataFolder = dataFolder;
        this.out = out;
    }

    ExpectedResult generate() throws IOException {
        Files.createDirectories(dataFolder);
        deleteOldManifests();
        for (int vesselNumber = 1; vesselNumber <= VESSEL_COUNT; vesselNumber++) {
            writeManifest(vesselNumber);
        }
        ExpectedResult expected =
                new ExpectedResult(grandTotalKg, overweightContainers, overweightFlags.size());
        expected.writeTo(dataFolder);
        out.println("Generated " + VESSEL_COUNT + " files. Expected: grand total "
                + grandTotalKg + ", overweight containers " + overweightContainers + ", "
                + overweightFlags.size() + " overweight flags.");
        return expected;
    }

    private void deleteOldManifests() throws IOException {
        try (DirectoryStream<Path> oldManifests =
                     Files.newDirectoryStream(dataFolder, BatchTally.MANIFEST_PATTERN)) {
            for (Path oldManifest : oldManifests) {
                Files.delete(oldManifest);
            }
        }
    }

    private void writeManifest(int vesselNumber) throws IOException {
        StringBuilder lines = new StringBuilder();
        for (int containerNumber = 1; containerNumber <= CONTAINERS_PER_VESSEL; containerNumber++) {
            lines.append(nextContainerLine(vesselNumber, containerNumber));
        }
        Files.writeString(dataFolder.resolve(vesselName(vesselNumber) + "_manifest.log"),
                lines.toString());
    }

    private String nextContainerLine(int vesselNumber, int containerNumber) {
        String vessel = vesselName(vesselNumber);
        String container = String.format("DUA%03d-%02d", vesselNumber, containerNumber);
        boolean export = random.nextBoolean();
        long weightKg = MINIMUM_WEIGHT_KG + random.nextInt(WEIGHT_SPREAD_KG);
        ConsignmentType type = export ? ConsignmentType.EXPORT : ConsignmentType.DOMESTIC;
        long limitKg = independentLimitKg(type);
        grandTotalKg += weightKg;
        if (weightKg > limitKg) {
            overweightContainers++;
            overweightFlags.add("Overweight: " + container + " on " + vessel + ", " + weightKg
                    + " kg (" + (export ? "export" : "domestic") + " limit " + limitKg + ")");
        }
        return vessel + "," + container + "," + (export ? "EXPORT" : "DOMESTIC") + ","
                + weightKg + "\n";
    }

    // No default branch: a new ConsignmentType will not compile until its limit is stated here.
    private long independentLimitKg(ConsignmentType type) {
        return switch (type) {
            case EXPORT -> EXPORT_LIMIT_KG;
            case DOMESTIC -> DOMESTIC_LIMIT_KG;
        };
    }

    private String vesselName(int vesselNumber) {
        return String.format("VESSEL_%03d", vesselNumber);
    }
}
