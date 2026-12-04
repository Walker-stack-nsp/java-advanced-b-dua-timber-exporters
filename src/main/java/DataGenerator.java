import java.io.IOException;
import java.io.PrintStream;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

// Only the limits are repeated here on purpose: the expected answer must not use checked code.
class DataGenerator {

    private static final long SEED = 42;
    private static final int VESSEL_COUNT = 150;
    private static final int CONTAINERS_PER_VESSEL = 60;
    private static final long MINIMUM_WEIGHT_KG = 16000;
    private static final int WEIGHT_SPREAD_KG = 10600;
    private static final long EXPORT_LIMIT_KG = 26000;
    private static final long DOMESTIC_LIMIT_KG = 28000;

    private final ManifestFolder folder;
    private final PrintStream out;
    private final Random random = new Random(SEED);
    private final Set<String> overweightFlags = new HashSet<>();
    private long grandTotalKg;
    private long overweightContainers;

    DataGenerator(ManifestFolder folder, PrintStream out) {
        this.folder = folder;
        this.out = out;
    }

    ExpectedResult generate() throws IOException {
        folder.createOrClear();
        for (int vesselNumber = 1; vesselNumber <= VESSEL_COUNT; vesselNumber++) {
            writeManifest(vesselNumber);
        }
        ExpectedResult expected =
                new ExpectedResult(grandTotalKg, overweightContainers, overweightFlags.size());
        expected.writeTo(folder);
        out.println("Generated " + VESSEL_COUNT + " files. Expected: grand total "
                + grandTotalKg + ", overweight containers " + overweightContainers + ", "
                + overweightFlags.size() + " overweight flags.");
        return expected;
    }

    private void writeManifest(int vesselNumber) throws IOException {
        StringBuilder lines = new StringBuilder();
        for (int containerNumber = 1; containerNumber <= CONTAINERS_PER_VESSEL; containerNumber++) {
            lines.append(nextContainerLine(vesselNumber, containerNumber));
        }
        folder.writeManifest(vesselName(vesselNumber), lines.toString());
    }

    private String nextContainerLine(int vesselNumber, int containerNumber) {
        String vessel = vesselName(vesselNumber);
        String container = String.format("DUA%03d-%02d", vesselNumber, containerNumber);
        boolean export = random.nextBoolean();
        ConsignmentType type = export ? ConsignmentType.EXPORT : ConsignmentType.DOMESTIC;
        long weightKg = MINIMUM_WEIGHT_KG + random.nextInt(WEIGHT_SPREAD_KG);
        long limitKg = independentLimitKg(type);
        grandTotalKg += weightKg;
        if (weightKg > limitKg) {
            overweightContainers++;
            overweightFlags.add("Overweight: " + container + " on " + vessel + ", " + weightKg
                    + " kg (" + type.label() + " limit " + limitKg + ")");
        }
        return vessel + "," + container + "," + type.name() + "," + weightKg + "\n";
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
