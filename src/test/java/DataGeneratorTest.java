import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DataGeneratorTest {

    // These three numbers are in the starter repository's data/EXPECTED.txt.
    private static final long STARTER_GRAND_TOTAL_KG = 191_802_923;
    private static final long STARTER_OVERWEIGHT_CONTAINERS = 251;
    private static final int STARTER_OVERWEIGHT_FLAGS = 251;
    private static final long MANIFEST_COUNT_PLUS_EXPECTED_FILE = 151;

    @TempDir
    Path dataFolder;

    @Test
    void generatesTheSameExpectedAnswerAsTheStarterData() throws Exception {
        ExpectedResult expected = TestData.generateInto(dataFolder);

        assertEquals(new ExpectedResult(STARTER_GRAND_TOTAL_KG, STARTER_OVERWEIGHT_CONTAINERS,
                STARTER_OVERWEIGHT_FLAGS), expected,
                "The generator no longer reproduces the starter data (seed or constants changed)");
    }

    @Test
    void writesOneManifestPerVesselAndTheExpectedFile() throws Exception {
        TestData.generateInto(dataFolder);

        try (Stream<Path> files = Files.list(dataFolder)) {
            assertEquals(MANIFEST_COUNT_PLUS_EXPECTED_FILE, files.count());
        }
    }

    @Test
    void theTallyAgreesWithTheExpectedAnswerItDidNotHelpToCompute() throws Exception {
        ExpectedResult expected = TestData.generateInto(dataFolder);

        Tally tally = new TallyJob(new ManifestFolder(dataFolder)).tally(4);

        assertEquals(expected.grandTotalKg(), tally.grandTotalKg());
        assertEquals(expected.overweightContainers(), tally.overweightContainers());
        assertEquals(expected.overweightFlags(), tally.warnings().size());
    }
}
