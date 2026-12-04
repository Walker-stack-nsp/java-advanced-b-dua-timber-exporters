import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ExitCodeTest {

    @Test
    void keepsTheNumbersThatSchedulersRelyOn() {
        assertEquals(0, ExitCode.OK.code());
        assertEquals(2, ExitCode.RECORDS_REJECTED.code());
        assertEquals(3, ExitCode.UNKNOWN_COMMAND.code());
    }
}
