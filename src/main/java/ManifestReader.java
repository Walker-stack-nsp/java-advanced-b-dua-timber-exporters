import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Path;

class ManifestReader extends BufferedReader {

    ManifestReader(Path manifest) throws IOException {
        super(new FileReader(manifest.toFile()));
        ReaderCounts.recordOpened();
    }

    @Override
    public void close() throws IOException {
        ReaderCounts.recordClosed();
        super.close();
    }
}
