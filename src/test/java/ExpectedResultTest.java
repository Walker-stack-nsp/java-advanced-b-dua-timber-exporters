import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ExpectedResultTest {

    @TempDir
    Path dataFolder;

    private ManifestFolder folder() {
        return new ManifestFolder(dataFolder);
    }

    @Test
    void readsBackWhatItWrote() throws IOException {
        ExpectedResult expected = new ExpectedResult(191802923, 251, 250);

        expected.writeTo(folder());

        assertEquals(expected, ExpectedResult.readFrom(folder()));
    }

    @Test
    void matchesATallyWithTheSameTotalCountAndFlags() {
        Tally tally = new Tally();
        tally.addWeight("VESSEL_001", 30000);
        tally.addOverweight("flag");

        assertTrue(new ExpectedResult(30000, 1, 1).matches(tally));
    }

    @Test
    void doesNotMatchATallyThatIsMissingAFlag() {
        Tally tally = new Tally();
        tally.addWeight("VESSEL_001", 30000);

        assertFalse(new ExpectedResult(30000, 0, 1).matches(tally));
    }

    @Test
    void describesTheDifferenceInTheSameWordsAsTheStressReport() {
        Tally tally = new Tally();
        tally.addWeight("VESSEL_001", 30000);

        assertEquals("grand 30000 (expected 40000), overweight containers 0 (expected 2),"
                + " overweight flags 0 (expected 2)",
                new ExpectedResult(40000, 2, 2).describeDifference(tally));
    }
}
