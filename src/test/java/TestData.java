import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;

// Builds sample manifests in a test's own temporary folder, so no test needs the real data/.
final class TestData {

    private TestData() {
    }

    static ExpectedResult generateInto(Path folder) throws IOException {
        PrintStream ignoredOutput = new PrintStream(new ByteArrayOutputStream());
        return new DataGenerator(new ManifestFolder(folder), ignoredOutput).generate();
    }
}
