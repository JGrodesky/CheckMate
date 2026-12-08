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
 * Guards the dependency rules that keep the two halves of the project apart.
 *
 * The classifier code (package ml) is written separately and plugged in through
 * PredictionService.Classifier and ClassifierProvider. If any of the other packages started
 * importing ml directly, adding the trained model would mean editing them again. The other rules
 * keep the layers pointing one way: ui, then application, then data, then model.
 */
class LayeringTest {

    private static final Path SOURCES = Path.of("src", "main", "java", "com", "checkmate");

    @Test
    @DisplayName("Test 2.3.3 - application, data, model and ui do not use the ml package")
    void nothingOutsideMlImportsMl() throws IOException {
        List<String> offenders = new ArrayList<>();
        for (String layer : new String[] {"application", "data", "model", "ui"}) {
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
        assertTrue(offenders.isEmpty(), "these files point the wrong way: " + offenders);
    }

    /** Names of the source files under a path that contain any of the given import prefixes. */
    private static List<String> filesMentioning(Path path, String... prefixes) throws IOException {
        List<String> found = new ArrayList<>();
        if (!Files.exists(path)) {
            return found;
        }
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
