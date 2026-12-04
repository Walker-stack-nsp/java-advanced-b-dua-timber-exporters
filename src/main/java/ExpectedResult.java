import java.io.IOException;
import java.nio.file.Files;

record ExpectedResult(long grandTotalKg, long overweightContainers, int overweightFlags) {

    private static final String FILE_NAME = "EXPECTED.txt";
    private static final int FIELD_COUNT = 3;

    static ExpectedResult readFrom(ManifestFolder folder) throws IOException {
        String text = Files.readString(folder.resolve(FILE_NAME)).trim();
        String[] fields = text.split(",", -1);
        if (fields.length != FIELD_COUNT) {
            throw new IOException(FILE_NAME + " must hold " + FIELD_COUNT
                    + " numbers separated by commas but holds: " + text);
        }
        try {
            return new ExpectedResult(Long.parseLong(fields[0]), Long.parseLong(fields[1]),
                    Integer.parseInt(fields[2]));
        } catch (NumberFormatException e) {
            throw new IOException(
                    FILE_NAME + " must hold only whole numbers but holds: " + text, e);
        }
    }

    void writeTo(ManifestFolder folder) throws IOException {
        Files.writeString(folder.resolve(FILE_NAME),
                grandTotalKg + "," + overweightContainers + "," + overweightFlags + "\n");
    }

    boolean matches(Tally tally) {
        return tally.grandTotalKg() == grandTotalKg
                && tally.overweightContainers() == overweightContainers
                && tally.warnings().size() == overweightFlags;
    }

    String describeDifference(Tally tally) {
        return "grand " + tally.grandTotalKg() + " (expected " + grandTotalKg
                + "), overweight containers " + tally.overweightContainers()
                + " (expected " + overweightContainers + "), overweight flags "
                + tally.warnings().size() + " (expected " + overweightFlags + ")";
    }
}
