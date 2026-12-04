import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import org.junit.jupiter.api.Test;

class TallyReportTest {

    // The exact text is checked on purpose: the brief requires the same report as the original.

    private final ByteArrayOutputStream captured = new ByteArrayOutputStream();
    private final TallyReport report = new TallyReport(new PrintStream(captured, true));

    @Test
    void printsTheTotalsAndTheFirstFiveFlags() {
        Tally tally = new Tally();
        tally.addWeight("VESSEL_001", 30000);
        for (int flag = 1; flag <= 6; flag++) {
            tally.addOverweight("flag " + flag);
        }

        report.print(tally);

        assertEquals("1 vessels loaded, 30000 kg in total.\n"
                + "6 containers over their legal limit, for example:\n"
                + "  flag 1\n  flag 2\n  flag 3\n  flag 4\n  flag 5\n", output());
    }

    @Test
    void addsARejectedSectionOnlyWhenRecordsWereRejected() {
        Tally tally = new Tally();
        tally.addRejected("VESSEL_001_manifest.log line 3: bad");

        report.print(tally);

        assertEquals("0 vessels loaded, 0 kg in total.\n"
                + "0 containers over their legal limit, for example:\n"
                + "1 records rejected and not counted, for example:\n"
                + "  VESSEL_001_manifest.log line 3: bad\n", output());
    }

    private String output() {
        return captured.toString().replace("\r\n", "\n");
    }
}
