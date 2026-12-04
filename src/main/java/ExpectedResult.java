import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

record ExpectedResult(long grandTotalKg, long overweightContainers, int overweightFlags) {

    private static final String FILE_NAME = "EXPECTED.txt";

    static ExpectedResult readFrom(Path dataFolder) throws IOException {
        String[] fields = Files.readString(dataFolder.resolve(FILE_NAME)).trim().split(",");
        return new ExpectedResult(Long.parseLong(fields[0]), Long.parseLong(fields[1]),
                Integer.parseInt(fields[2]));
    }

    void writeTo(Path dataFolder) throws IOException {
        Files.writeString(dataFolder.resolve(FILE_NAME),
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
