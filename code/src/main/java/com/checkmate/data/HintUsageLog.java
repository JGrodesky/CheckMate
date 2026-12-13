package com.checkmate.data;

import com.checkmate.model.HintEvent;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Records each hint request for usability analysis.
 *
 * Events are kept in memory while the program runs and, if a file path is given, also appended to a
 * small CSV so the usability study (4.2) can count hint use per position. With no path the log
 * stays in memory, which is what the tests use.
 */
public class HintUsageLog {

    private static final String HEADER = "requestTime,sessionId,positionId,hintCount";

    private final Path csvPath;
    private final List<HintEvent> events = new ArrayList<>();

    public HintUsageLog() {
        this(null);
    }

    public HintUsageLog(Path csvPath) {
        this.csvPath = csvPath;
    }

    /**
     * Records one hint request.
     *
     * @throws UncheckedIOException if the CSV cannot be written. HintService catches this, because
     *                              showing the hints matters more than logging them.
     */
    public void record(UUID sessionId, String positionId, int count) {
        if (sessionId == null || positionId == null) {
            throw new IllegalArgumentException("a hint event needs a session and a position");
        }
        if (count < 0) {
            throw new IllegalArgumentException("hint count cannot be negative");
        }
        HintEvent event = new HintEvent(sessionId, positionId, count, Instant.now());
        events.add(event);
        if (csvPath != null) {
            writeCsv(event);
        }
    }

    /** Every event recorded by this instance, oldest first. */
    public List<HintEvent> events() {
        return Collections.unmodifiableList(events);
    }

    public Path csvPath() {
        return csvPath;
    }

    private void writeCsv(HintEvent event) {
        try {
            if (csvPath.getParent() != null) {
                Files.createDirectories(csvPath.getParent());
            }
            boolean fresh = !Files.exists(csvPath) || Files.size(csvPath) == 0;
            String line = event.requestTime() + "," + event.sessionId() + ","
                    + csv(event.positionId()) + "," + event.hintCount() + System.lineSeparator();
            String text = fresh ? HEADER + System.lineSeparator() + line : line;
            Files.writeString(csvPath, text, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException("could not write the hint log", e);
        }
    }

    /** FENs contain commas only in unusual input, but quoting keeps the CSV readable anyway. */
    private static String csv(String value) {
        return value.contains(",") || value.contains("\"")
                ? '"' + value.replace("\"", "\"\"") + '"'
                : value;
    }
}
