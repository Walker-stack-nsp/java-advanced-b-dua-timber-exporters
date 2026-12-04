import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ReaderCountsTest {

    @Test
    void countsOpenedAndClosedReadersSeparatelyUntilReset() {
        ReaderCounts.reset();

        ReaderCounts.recordOpened();
        ReaderCounts.recordOpened();
        ReaderCounts.recordClosed();

        assertEquals(2, ReaderCounts.opened());
        assertEquals(1, ReaderCounts.closed());

        ReaderCounts.reset();

        assertEquals(0, ReaderCounts.opened());
        assertEquals(0, ReaderCounts.closed());
    }
}
