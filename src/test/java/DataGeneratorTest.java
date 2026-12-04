import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DataGeneratorTest {

    @TempDir
    Path dataFolder;

    @Test
    void generatesTheSameExpectedAnswerAsTheStarterData() throws Exception {
        ExpectedResult expected = generate();

        assertEquals(new ExpectedResult(191802923, 251, 251), expected);
    }

    @Test
    void writesOneManifestPerVesselAndTheExpectedFile() throws Exception {
        generate();

        try (Stream<Path> files = Files.list(dataFolder)) {
            assertEquals(151L, files.count());
        }
    }

    @Test
    void theTallyAgreesWithTheExpectedAnswerItDidNotHelpToCompute() throws Exception {
        ExpectedResult expected = generate();

        Tally tally = new TallyJob(new ManifestFolder(dataFolder)).tally(4);

        assertEquals(expected.grandTotalKg(), tally.grandTotalKg());
        assertEquals(expected.overweightContainers(), tally.overweightContainers());
        assertEquals(expected.overweightFlags(), tally.warnings().size());
    }

    private ExpectedResult generate() throws Exception {
        PrintStream ignoredOutput = new PrintStream(new ByteArrayOutputStream());
        return new DataGenerator(new ManifestFolder(dataFolder), ignoredOutput).generate();
    }
}
