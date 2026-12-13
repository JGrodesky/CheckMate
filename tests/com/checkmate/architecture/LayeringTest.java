package com.checkmate.architecture;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Guards the dependency rules that keep the layers pointing one way: ui, then application, then
 * ml and data, then model. The classifier code (package ml) is called only by the application
 * layer, through PredictionService, and itself uses nothing but the shared model package.
 */
class LayeringTest {

    private static final Path SOURCES = Path.of("src", "main", "java", "com", "checkmate");

    @Test
    @DisplayName("Test 2.3.3 - only the application layer uses the ml package")
    void nothingOutsideMlImportsMl() throws IOException {
        List<String> offenders = new ArrayList<>();
        for (String layer : new String[] {"data", "model", "ui"}) {
            offenders.addAll(filesMentioning(SOURCES.resolve(layer), "com.checkmate.ml"));
        }
        offenders.addAll(filesMentioning(SOURCES.resolve("CheckMateApp.java"), "com.checkmate.ml"));
        assertTrue(offenders.isEmpty(), "these files depend on the ml package: " + offenders);
    }

    @Test
    @DisplayName("Test 2.3.3 - the layers only depend downwards")
    void layersPointOneWay() throws IOException {
        List<String> offenders = new ArrayList<>();
        offenders.addAll(filesMentioning(SOURCES.resolve("model"), "com.checkmate.application",
                "com.checkmate.data", "com.checkmate.ui"));
        offenders.addAll(filesMentioning(SOURCES.resolve("data"), "com.checkmate.application",
                "com.checkmate.ui"));
        offenders.addAll(filesMentioning(SOURCES.resolve("application"), "com.checkmate.ui"));
        offenders.addAll(filesMentioning(SOURCES.resolve("ml"), "com.checkmate.application",
                "com.checkmate.data", "com.checkmate.ui"));
        assertTrue(offenders.isEmpty(), "these files point the wrong way: " + offenders);
    }

    /**
     * Names of the source files under a path that contain any of the given import prefixes.
     *
     * A missing folder fails the test instead of counting as "nothing found": the paths are
     * relative, so running the tests from the wrong folder would otherwise pass without checking
     * anything. Maven runs them from code/, where src/main/java is.
     */
    private static List<String> filesMentioning(Path path, String... prefixes) throws IOException {
        List<String> found = new ArrayList<>();
        assertTrue(Files.exists(path), path.toAbsolutePath()
                + " does not exist; run the tests from the code folder");
        try (Stream<Path> files = Files.walk(path)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                String text = Files.readString(file);
                for (String prefix : prefixes) {
                    if (text.contains("import " + prefix)) {
                        found.add(file.getFileName() + " -> " + prefix);
                    }
                }
            }
        }
        return found;
    }
}
