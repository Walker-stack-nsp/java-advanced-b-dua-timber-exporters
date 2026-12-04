import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ManifestFolderTest {

    @TempDir
    Path path;

    @Test
    void listsOnlyManifestFilesInNameOrder() throws IOException {
        Files.writeString(path.resolve("VESSEL_002_manifest.log"), "");
        Files.writeString(path.resolve("VESSEL_001_manifest.log"), "");
        Files.writeString(path.resolve("EXPECTED.txt"), "");

        List<Path> manifests = new ManifestFolder(path).listManifests();

        assertEquals(List.of(path.resolve("VESSEL_001_manifest.log"),
                path.resolve("VESSEL_002_manifest.log")), manifests);
    }

    @Test
    void createOrClearRemovesOldManifestsButKeepsOtherFiles() throws IOException {
        Files.writeString(path.resolve("VESSEL_001_manifest.log"), "old");
        Files.writeString(path.resolve("EXPECTED.txt"), "keep");

        new ManifestFolder(path).createOrClear();

        assertEquals(List.of(), new ManifestFolder(path).listManifests());
        assertEquals("keep", Files.readString(path.resolve("EXPECTED.txt")));
    }

    @Test
    void createOrClearCreatesAMissingFolder() throws IOException {
        Path missing = path.resolve("new-data");

        new ManifestFolder(missing).createOrClear();

        assertEquals(true, Files.isDirectory(missing));
    }

    @Test
    void writesAManifestNamedAfterItsVessel() throws IOException {
        new ManifestFolder(path).writeManifest("VESSEL_007", "line\n");

        assertEquals("line\n", Files.readString(path.resolve("VESSEL_007_manifest.log")));
    }
}
