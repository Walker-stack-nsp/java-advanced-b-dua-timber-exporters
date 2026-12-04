import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ManifestRecordTest {

    @Test
    void readsAllFourFieldsOfAValidLine() {
        ManifestRecord record = ManifestRecord.parse("VESSEL_001,DUA001-01,EXPORT,20000");

        assertEquals(new ManifestRecord("VESSEL_001", "DUA001-01", ConsignmentType.EXPORT, 20000),
                record);
    }

    @Test
    void rejectsAnUnknownConsignmentType() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> ManifestRecord.parse("VESSEL_001,DUA001-01,TRANSHIPMENT,40000"));

        assertEquals("unknown consignment type: TRANSHIPMENT", failure.getMessage());
    }

    @Test
    void rejectsALowerCaseConsignmentType() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> ManifestRecord.parse("VESSEL_001,DUA001-01,domestic,29000"));

        assertEquals("unknown consignment type: domestic", failure.getMessage());
    }

    @Test
    void rejectsAWeightThatIsNotANumber() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> ManifestRecord.parse("VESSEL_001,DUA001-01,EXPORT,2O000"));

        assertEquals("weight is not a whole number: 2O000", failure.getMessage());
    }

    @Test
    void rejectsALineWithTooFewFields() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> ManifestRecord.parse("VESSEL_001,DUA001-01"));

        assertEquals("expected 4 fields but found 2", failure.getMessage());
    }

    @Test
    void exportContainerIsOverweightAboveTwentySixThousandKilograms() {
        assertFalse(ManifestRecord.parse("V,C,EXPORT,26000").isOverweight());
        assertTrue(ManifestRecord.parse("V,C,EXPORT,26001").isOverweight());
    }

    @Test
    void domesticContainerIsOverweightAboveTwentyEightThousandKilograms() {
        assertFalse(ManifestRecord.parse("V,C,DOMESTIC,28000").isOverweight());
        assertTrue(ManifestRecord.parse("V,C,DOMESTIC,28001").isOverweight());
    }

    @Test
    void warningTextIsTheSameAsBeforeForAnExportContainer() {
        ManifestRecord record = ManifestRecord.parse("VESSEL_001,DUA001-23,EXPORT,26334");

        assertEquals("Overweight: DUA001-23 on VESSEL_001, 26334 kg (export limit 26000)",
                record.overweightWarning());
    }

    @Test
    void warningTextIsTheSameAsBeforeForADomesticContainer() {
        ManifestRecord record = ManifestRecord.parse("VESSEL_002,DUA002-05,DOMESTIC,28500");

        assertEquals("Overweight: DUA002-05 on VESSEL_002, 28500 kg (domestic limit 28000)",
                record.overweightWarning());
    }

    @Test
    void rejectsALineThatEndsWithACommaAndSoHasABlankWeight() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> ManifestRecord.parse("VESSEL_001,DUA001-01,EXPORT,"));

        assertEquals("weight is blank", failure.getMessage());
    }

    @Test
    void rejectsALineWithAnExtraTrailingComma() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> ManifestRecord.parse("VESSEL_001,DUA001-01,EXPORT,20000,"));

        assertEquals("expected 4 fields but found 5", failure.getMessage());
    }

    @Test
    void rejectsABlankVesselName() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> ManifestRecord.parse(" ,DUA001-01,EXPORT,20000"));

        assertEquals("vessel is blank", failure.getMessage());
    }
}
