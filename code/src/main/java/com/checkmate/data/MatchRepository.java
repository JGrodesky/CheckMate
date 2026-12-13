package com.checkmate.data;

import com.checkmate.model.Advantage;
import com.checkmate.model.EvalStatus;
import com.checkmate.model.EvaluationResult;
import com.checkmate.model.GameSession;
import com.checkmate.model.GameStatus;
import com.checkmate.model.GameSummary;
import com.checkmate.model.Move;
import com.checkmate.model.MoveRecord;
import com.checkmate.model.PieceType;
import com.checkmate.model.Position;
import com.checkmate.model.ReplayBranch;
import com.checkmate.model.SaveResult;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Reads and writes the match files. Saving a branch never replaces the game it came from.
 *
 * Layout (the fields are described in {@code docs/STORAGE.md}):
 * <ul>
 *   <li>{@code <root>/games/<gameId>.json} for original games</li>
 *   <li>{@code <root>/branches/<branchId>.json} for alternative lines</li>
 * </ul>
 * A file is first written next to its final name and then moved into place, so a save that is
 * interrupted cannot leave a half-written game behind.
 */
public class MatchRepository {

    private static final String GAME_FORMAT = "checkmate-game/1";
    private static final String BRANCH_FORMAT = "checkmate-branch/1";

    private final Path storageRoot;

    public MatchRepository(Path storageRoot) {
        this.storageRoot = storageRoot;
    }

    public Path storageRoot() {
        return storageRoot;
    }

    public Path gamePath(UUID gameId) {
        return storageRoot.resolve("games").resolve(gameId + ".json");
    }

    public Path branchPath(UUID branchId) {
        return storageRoot.resolve("branches").resolve(branchId + ".json");
    }

    // ------------------------------------------------------------------ games

    /** Saves (or overwrites) one game. Never throws: the result carries any failure message. */
    public SaveResult save(GameSession game) {
        try {
            writeAtomically(gamePath(game.gameId()), Json.write(gameToMap(game)));
            return SaveResult.ok();
        } catch (IOException | RuntimeException e) {
            return SaveResult.failed("could not save the game: " + e.getMessage());
        }
    }

    /**
     * @throws IllegalArgumentException when no file exists for this id
     * @throws IllegalStateException    when the file exists but is not a readable game
     */
    public GameSession load(UUID gameId) {
        Path path = gamePath(gameId);
        if (!Files.exists(path)) {
            throw new IllegalArgumentException("no saved game with id " + gameId);
        }
        try {
            String text = Files.readString(path, StandardCharsets.UTF_8);
            Map<String, Object> root = Json.object(Json.parse(text));
            if (!GAME_FORMAT.equals(Json.string(root, "format"))) {
                throw new IllegalArgumentException("unknown file format");
            }
            GameSession game = gameFromMap(root);
            if (!game.gameId().equals(gameId)) {
                throw new IllegalArgumentException("file contains a different game id");
            }
            return game;
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + path + ": " + e.getMessage(), e);
        } catch (RuntimeException e) {
            throw new IllegalStateException("saved game " + gameId + " is corrupt: " + e.getMessage(), e);
        }
    }

    /**
     * Removes one saved game and every alternative line that belongs to it.
     *
     * Branches are found by their {@code parentGameId}, so deleting a game cannot leave orphaned
     * branch files behind.
     *
     * @return true when a game file was actually removed
     * @throws java.io.UncheckedIOException when the files exist but cannot be deleted
     */
    public boolean delete(UUID gameId) {
        deleteBranchesFor(gameId);
        try {
            return Files.deleteIfExists(gamePath(gameId));
        } catch (IOException e) {
            throw new java.io.UncheckedIOException("could not delete game " + gameId, e);
        }
    }

    /**
     * Removes every saved game and every branch.
     *
     * @return how many game files were removed
     * @throws java.io.UncheckedIOException when the files exist but cannot be deleted
     */
    public int deleteAll() {
        int removed = deleteJsonFiles(storageRoot.resolve("games"));
        deleteJsonFiles(storageRoot.resolve("branches"));
        return removed;
    }

    private int deleteBranchesFor(UUID gameId) {
        Path dir = storageRoot.resolve("branches");
        int removed = 0;
        for (Path file : jsonFiles(dir)) {
            try {
                Map<String, Object> root = Json.object(Json.parse(Files.readString(file, StandardCharsets.UTF_8)));
                if (gameId.toString().equals(Json.string(root, "parentGameId"))) {
                    Files.deleteIfExists(file);
                    removed++;
                }
            } catch (IOException | RuntimeException e) {
                // A branch file we cannot read is left alone; it is not part of this game.
                System.err.println("Skipping unreadable branch file " + file + ": " + e.getMessage());
            }
        }
        return removed;
    }

    private int deleteJsonFiles(Path dir) {
        int removed = 0;
        for (Path file : jsonFiles(dir)) {
            try {
                if (Files.deleteIfExists(file)) {
                    removed++;
                }
            } catch (IOException e) {
                throw new java.io.UncheckedIOException("could not delete " + file, e);
            }
        }
        return removed;
    }

    private static List<Path> jsonFiles(Path dir) {
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(dir)) {
            return files.filter(p -> p.getFileName().toString().endsWith(".json")).toList();
        } catch (IOException e) {
            throw new java.io.UncheckedIOException("could not list " + dir, e);
        }
    }

    /** All saved games, newest first. Unreadable files are skipped with a warning. */
    public List<GameSummary> list() {
        Path dir = storageRoot.resolve("games");
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        List<GameSummary> summaries = new ArrayList<>();
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : files.filter(p -> p.getFileName().toString().endsWith(".json")).toList()) {
                try {
                    Map<String, Object> root = Json.object(Json.parse(Files.readString(file, StandardCharsets.UTF_8)));
                    GameSession game = gameFromMap(root);
                    summaries.add(game.summary());
                } catch (IOException | RuntimeException e) {
                    System.err.println("Skipping unreadable match file " + file + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.err.println("Cannot list saved games in " + dir + ": " + e.getMessage());
            return List.of();
        }
        summaries.sort(Comparator.comparing(GameSummary::startTime).reversed());
        return summaries;
    }

    // ---------------------------------------------------------------- branches

    /** Saves an alternative continuation under its own id; the parent game file is untouched. */
    public SaveResult saveBranch(ReplayBranch branch) {
        try {
            writeAtomically(branchPath(branch.branchId()), Json.write(branchToMap(branch)));
            return SaveResult.ok();
        } catch (IOException | RuntimeException e) {
            return SaveResult.failed("could not save the alternative line: " + e.getMessage());
        }
    }

    /** Loads a saved branch, e.g. when a review screen is reopened. */
    public ReplayBranch loadBranch(UUID branchId) {
        Path path = branchPath(branchId);
        if (!Files.exists(path)) {
            throw new IllegalArgumentException("no saved branch with id " + branchId);
        }
        try {
            Map<String, Object> root = Json.object(Json.parse(Files.readString(path, StandardCharsets.UTF_8)));
            if (!BRANCH_FORMAT.equals(Json.string(root, "format"))) {
                throw new IllegalArgumentException("unknown file format");
            }
            return branchFromMap(root);
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + path + ": " + e.getMessage(), e);
        } catch (RuntimeException e) {
            throw new IllegalStateException("saved branch " + branchId + " is corrupt: " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------ write

    private void writeAtomically(Path target, String content) throws IOException {
        Files.createDirectories(target.getParent());
        Path temp = target.resolveSibling(target.getFileName() + ".tmp");
        Files.writeString(temp, content, StandardCharsets.UTF_8);
        try {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    // ------------------------------------------------------------------- maps

    private Map<String, Object> gameToMap(GameSession game) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("format", GAME_FORMAT);
        root.put("gameId", game.gameId().toString());
        root.put("startTime", game.startTime().toString());
        if (game.endTime() != null) {
            root.put("endTime", game.endTime().toString());
        }
        root.put("status", game.status().name());
        if (game.title() != null) {
            root.put("title", game.title());
        }
        if (game.resignedBy() != null) {
            root.put("resignedBy", game.resignedBy().name());
        }
        root.put("startPosition", positionToMap(game.startPosition()));
        List<Object> records = new ArrayList<>();
        for (MoveRecord record : game.moves()) {
            records.add(recordToMap(record));
        }
        root.put("moves", records);
        return root;
    }

    private GameSession gameFromMap(Map<String, Object> root) {
        UUID gameId = UUID.fromString(Json.string(root, "gameId"));
        Instant startTime = Instant.parse(Json.string(root, "startTime"));
        GameStatus status = GameStatus.valueOf(Json.string(root, "status"));
        Position start = positionFromMap(Json.object(root.get("startPosition")));
        GameSession game = new GameSession(gameId, startTime, start);
        for (Object item : Json.array(root.get("moves"))) {
            game.append(recordFromMap(Json.object(item)));
        }
        game.setStatus(status);
        if (root.get("title") != null) {
            game.setTitle(Json.string(root, "title"));
        }
        if (root.get("resignedBy") != null) {
            game.restoreResignation(Advantage.valueOf(Json.string(root, "resignedBy")));
        }
        if (root.get("endTime") != null) {
            // Files from the first version have no end time, so they show no playing time.
            game.finish(Instant.parse(Json.string(root, "endTime")));
        }
        game.setCurrentEvaluation(game.moves().isEmpty()
                ? null
                : game.moves().get(game.moves().size() - 1).afterEval());
        return game;
    }

    private Map<String, Object> branchToMap(ReplayBranch branch) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("format", BRANCH_FORMAT);
        root.put("branchId", branch.branchId().toString());
        root.put("parentGameId", branch.parentGameId().toString());
        root.put("sourcePly", branch.sourcePly());
        root.put("base", positionToMap(branch.base()));
        root.put("current", positionToMap(branch.current()));
        root.put("currentEval", evaluationToMap(branch.currentEval()));
        List<Object> records = new ArrayList<>();
        for (MoveRecord record : branch.moves()) {
            records.add(recordToMap(record));
        }
        root.put("moves", records);
        return root;
    }

    private ReplayBranch branchFromMap(Map<String, Object> root) {
        UUID branchId = UUID.fromString(Json.string(root, "branchId"));
        UUID parentGameId = UUID.fromString(Json.string(root, "parentGameId"));
        int sourcePly = Json.integer(root, "sourcePly");
        Position base = positionFromMap(Json.object(root.get("base")));
        Position current = positionFromMap(Json.object(root.get("current")));
        EvaluationResult eval = evaluationFromMap(Json.object(root.get("currentEval")));
        ReplayBranch branch = new ReplayBranch(branchId, parentGameId, sourcePly, base, current, eval);
        for (Object item : Json.array(root.get("moves"))) {
            branch.append(recordFromMap(Json.object(item)));
        }
        return branch;
    }

    private Map<String, Object> positionToMap(Position position) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("fen", position.fen());
        map.put("prefixFens", new ArrayList<Object>(position.prefixFens()));
        return map;
    }

    private Position positionFromMap(Map<String, Object> map) {
        List<String> prefix = new ArrayList<>();
        Object raw = map.get("prefixFens");
        if (raw != null) {
            for (Object item : Json.array(raw)) {
                prefix.add(Json.string(item));
            }
        }
        return new Position(Json.string(map, "fen"), prefix);
    }

    private Map<String, Object> moveToMap(Move move) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("from", move.fromSquare());
        map.put("to", move.toSquare());
        map.put("promotion", move.promotion() == null ? null : move.promotion().name());
        return map;
    }

    private Move moveFromMap(Map<String, Object> map) {
        Object promotion = map.get("promotion");
        PieceType type = promotion == null ? null : PieceType.valueOf(Json.string(promotion));
        return new Move(Json.string(map, "from"), Json.string(map, "to"), type);
    }

    private Map<String, Object> evaluationToMap(EvaluationResult evaluation) {
        if (evaluation == null) {
            return null;
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("status", evaluation.status().name());
        map.put("label", evaluation.label() == null ? null : evaluation.label().name());
        map.put("modelVersion", evaluation.modelVersion());
        return map;
    }

    private EvaluationResult evaluationFromMap(Map<String, Object> map) {
        if (map == null) {
            throw new IllegalArgumentException("missing evaluation");
        }
        EvalStatus status = EvalStatus.valueOf(Json.string(map, "status"));
        Object label = map.get("label");
        Advantage advantage = label == null ? null : Advantage.valueOf(Json.string(label));
        Object version = map.get("modelVersion");
        return new EvaluationResult(status, advantage, version == null ? "unknown" : Json.string(version));
    }

    private Map<String, Object> recordToMap(MoveRecord record) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("ply", record.ply());
        map.put("move", moveToMap(record.move()));
        map.put("before", positionToMap(record.before()));
        map.put("after", positionToMap(record.after()));
        map.put("beforeEval", evaluationToMap(record.beforeEval()));
        map.put("afterEval", evaluationToMap(record.afterEval()));
        map.put("gameChanging", record.gameChanging());
        return map;
    }

    private MoveRecord recordFromMap(Map<String, Object> map) {
        int ply = Json.integer(map, "ply");
        Move move = moveFromMap(Json.object(map.get("move")));
        Position before = positionFromMap(Json.object(map.get("before")));
        Position after = positionFromMap(Json.object(map.get("after")));
        EvaluationResult beforeEval = evaluationFromMap(Json.object(map.get("beforeEval")));
        EvaluationResult afterEval = evaluationFromMap(Json.object(map.get("afterEval")));
        // The flag is stored for transparency, but it is rebuilt from the two evaluations so a
        // hand-edited file cannot invent a swing that the predictions do not support.
        return MoveRecord.create(ply, move, before, after, beforeEval, afterEval);
    }
}
