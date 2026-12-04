import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class TallyTest {

    @Test
    void addsUpTheWeightsOfTheSameVessel() {
        Tally tally = new Tally();

        tally.addWeight("VESSEL_001", 20000);
        tally.addWeight("VESSEL_001", 5000);

        assertEquals(25000L, tally.grandTotalKg());
        assertEquals(1, tally.vesselCount());
    }

    @Test
    void countsEveryOverweightContainerButKeepsOneFlagPerMessage() {
        Tally tally = new Tally();

        tally.addOverweight("Overweight: DUA001-01");
        tally.addOverweight("Overweight: DUA001-01");

        assertEquals(2L, tally.overweightContainers());
        assertEquals(List.of("Overweight: DUA001-01"), tally.warnings());
    }

    @Test
    void mergeAddsWeightsCountsAndFlagsFromAnotherTally() {
        Tally first = new Tally();
        first.addWeight("VESSEL_001", 20000);
        first.addOverweight("Overweight: DUA001-01");
        Tally second = new Tally();
        second.addWeight("VESSEL_001", 5000);
        second.addWeight("VESSEL_002", 7000);
        second.addOverweight("Overweight: DUA002-01");

        first.merge(second);

        assertEquals(32000L, first.grandTotalKg());
        assertEquals(2, first.vesselCount());
        assertEquals(2L, first.overweightContainers());
        assertEquals(2, first.warnings().size());
    }

    @Test
    void mergeKeepsTheRejectedRecordsOfBothTallies() {
        Tally first = new Tally();
        first.addRejected("first.log line 1: bad");
        Tally second = new Tally();
        second.addRejected("second.log line 2: bad");

        first.merge(second);

        assertEquals(List.of("first.log line 1: bad", "second.log line 2: bad"),
                first.rejectedRecords());
    }
}
