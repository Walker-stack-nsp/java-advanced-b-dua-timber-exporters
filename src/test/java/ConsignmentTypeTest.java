import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ConsignmentTypeTest {

    @Test
    void everyTypeCanBeReadFromItsNameInAManifest() {
        for (ConsignmentType type : ConsignmentType.values()) {
            assertEquals(type, ConsignmentType.fromManifestValue(type.name()));
        }
    }

    @Test
    void everyTypeHasALabelAndALimit() {
        for (ConsignmentType type : ConsignmentType.values()) {
            assertFalse(type.label().isBlank());
            assertTrue(type.limitKg() > 0);
        }
    }
}
