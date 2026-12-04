import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

class ManifestFolder {

    private static final String MANIFEST_PATTERN = "*.log";
    private static final String MANIFEST_SUFFIX = "_manifest.log";

    private final Path path;

    ManifestFolder(Path path) {
        this.path = path;
    }

    List<Path> listManifests() throws IOException {
        List<Path> manifests = new ArrayList<>();
        try (DirectoryStream<Path> found = Files.newDirectoryStream(path, MANIFEST_PATTERN)) {
            for (Path manifest : found) {
                manifests.add(manifest);
            }
        }
        manifests.sort(Comparator.naturalOrder());
        return manifests;
    }

    void createOrClear() throws IOException {
        Files.createDirectories(path);
        for (Path oldManifest : listManifests()) {
            Files.delete(oldManifest);
        }
    }

    void writeManifest(String vessel, String content) throws IOException {
        Files.writeString(resolve(vessel + MANIFEST_SUFFIX), content);
    }

    Path resolve(String fileName) {
        return path.resolve(fileName);
    }
}
