package com.checkmate;

import com.checkmate.application.PredictionService;
import com.checkmate.application.RulesAdapter;
import com.checkmate.data.MatchRepository;
import com.checkmate.model.Advantage;
import com.checkmate.model.EvaluationResult;
import com.checkmate.model.GameSession;
import com.checkmate.model.GameSummary;
import com.checkmate.model.Move;
import com.checkmate.model.MoveRecord;
import com.checkmate.model.Position;
import com.checkmate.model.ReplayBranch;
import com.checkmate.model.SaveResult;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The toy fixtures from section 2.2 of the design document: games G1 and G2, branch B1 and the
 * positions P0 to P3, A1 to A3, H and Z.
 *
 * Every call builds fresh objects, so one test cannot leak state into another. The evaluations are
 * written down by hand and do not come from any classifier, which is what lets the tests check
 * exact flags without training anything.
 */
public final class Fixtures {

    public static final UUID G1 = UUID.fromString("00000000-0000-0000-0000-000000000001");
    public static final UUID G2 = UUID.fromString("00000000-0000-0000-0000-000000000002");
    public static final UUID B1 = UUID.fromString("00000000-0000-0000-0000-000000000003");

    public static final String TOY = "toy-v1";

    public static final String P0_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
    public static final String P1_FEN = "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1";
    public static final String P2_FEN = "rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq e6 0 2";
    public static final String P3_FEN = "rnbqkbnr/pppp1ppp/8/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R b KQkq - 1 2";
    public static final String A1_FEN = "rnbqkbnr/pppppppp/8/8/3P4/8/PPP1PPPP/RNBQKBNR b KQkq d3 0 1";
    public static final String A2_FEN = "rnbqkbnr/ppp1pppp/8/3p4/3P4/8/PPP1PPPP/RNBQKBNR w KQkq d6 0 2";
    public static final String A3_FEN = "rnbqkbnr/ppp1pppp/8/3p4/3P1B2/8/PPP1PPPP/RN1QKBNR b KQkq - 1 2";
    public static final String H_FEN = "7k/P7/8/8/8/8/8/7K w - - 0 1";
    public static final String Z_FEN = "k7/8/1QK5/8/8/8/8/8 b - - 0 1";

    public static final Move E2E4 = new Move("e2", "e4");
    public static final Move E7E5 = new Move("e7", "e5");
    public static final Move G1F3 = new Move("g1", "f3");
    public static final Move D2D4 = new Move("d2", "d4");
    public static final Move D7D5 = new Move("d7", "d5");
    public static final Move C1F4 = new Move("c1", "f4");

    private static final Instant START = Instant.parse("2026-01-01T12:00:00Z");

    private Fixtures() {
    }

    // ------------------------------------------------------------- positions

    public static Position p0() {
        return Position.of(P0_FEN);
    }

    public static Position p1() {
        return new Position(P1_FEN, List.of(P0_FEN));
    }

    public static Position p2() {
        return new Position(P2_FEN, List.of(P0_FEN, P1_FEN));
    }

    public static Position p3() {
        return new Position(P3_FEN, List.of(P0_FEN, P1_FEN, P2_FEN));
    }

    public static Position a1() {
        return new Position(A1_FEN, List.of(P0_FEN));
    }

    public static Position a2() {
        return new Position(A2_FEN, List.of(P0_FEN, A1_FEN));
    }

    public static Position a3() {
        return new Position(A3_FEN, List.of(P0_FEN, A1_FEN, A2_FEN));
    }

    public static Position h() {
        return Position.of(H_FEN);
    }

    public static Position z() {
        return Position.of(Z_FEN);
    }

    // ----------------------------------------------------------- evaluations

    public static EvaluationResult white() {
        return EvaluationResult.ok(Advantage.WHITE, TOY);
    }

    public static EvaluationResult black() {
        return EvaluationResult.ok(Advantage.BLACK, TOY);
    }

    public static EvaluationResult neutral() {
        return EvaluationResult.ok(Advantage.NEUTRAL, TOY);
    }

    public static EvaluationResult unavailable() {
        return EvaluationResult.unavailable(TOY);
    }

    // ----------------------------------------------------------------- games

    public static GameSession emptyGame(UUID id) {
        GameSession game = new GameSession(id, START, p0());
        game.setCurrentEvaluation(white());
        return game;
    }

    /** G1: e2e4 (WHITE to BLACK), e7e5 (unchanged), g1f3 (BLACK to WHITE). */
    public static GameSession game1() {
        GameSession game = emptyGame(G1);
        add(game, 1, E2E4, p0(), p1(), white(), black());
        add(game, 2, E7E5, p1(), p2(), black(), black());
        add(game, 3, G1F3, p2(), p3(), black(), white());
        return game;
    }

    /** G2: a separate original game with one unflagged move. */
    public static GameSession game2() {
        GameSession game = emptyGame(G2);
        add(game, 1, D2D4, p0(), a1(), white(), white());
        return game;
    }

    /** B1: the alternative line d2d4, d7d5, c1f4 with evaluations UNAVAILABLE, BLACK, WHITE. */
    public static ReplayBranch branch1() {
        ReplayBranch branch = new ReplayBranch(B1, G1, 1, p0(), p0(), white());
        branch.append(MoveRecord.create(1, D2D4, p0(), a1(), white(), unavailable()));
        branch.append(MoveRecord.create(2, D7D5, a1(), a2(), unavailable(), black()));
        branch.append(MoveRecord.create(3, C1F4, a2(), a3(), black(), white()));
        return branch;
    }

    private static void add(GameSession game, int ply, Move move, Position before, Position after,
                            EvaluationResult prior, EvaluationResult next) {
        game.append(MoveRecord.create(ply, move, before, after, prior, next));
        game.setCurrentEvaluation(next);
    }

    // ------------------------------------------------------------- helpers

    /** A prediction service whose classifier is the given table of answers. */
    public static PredictionService service(PredictionService.Classifier classifier) {
        return new PredictionService(classifier, TOY);
    }

    /**
     * One move record as a single line: ply, move, before and after FEN with their earlier
     * positions, the two evaluations and the flag. Tests compare these lines so a mismatch shows
     * exactly which field differs.
     */
    public static String describe(MoveRecord record) {
        return record.ply() + " " + record.move().coordinates()
                + " | " + record.before().fen() + " " + record.before().prefixFens()
                + " -> " + record.after().fen() + " " + record.after().prefixFens()
                + " | " + describe(record.beforeEval()) + " -> " + describe(record.afterEval())
                + " | flag=" + record.gameChanging();
    }

    public static String describe(EvaluationResult evaluation) {
        return evaluation.status() + "/" + evaluation.label() + "/" + evaluation.modelVersion();
    }

    public static List<String> describe(List<MoveRecord> records) {
        return records.stream().map(Fixtures::describe).toList();
    }

    // ------------------------------------------------------------- doubles

    /**
     * A repository double that keeps games in memory and stores a deep copy of every save. It
     * extends the real class so the production types still line up.
     */
    public static class RecordingRepository extends MatchRepository {

        public final Map<UUID, GameSession> games = new LinkedHashMap<>();
        public final Map<UUID, ReplayBranch> branches = new LinkedHashMap<>();
        public final List<GameSession> savedGames = new ArrayList<>();
        public final List<ReplayBranch> savedBranches = new ArrayList<>();

        public RecordingRepository() {
            super(Path.of("unused-in-tests"));
        }

        @Override
        public SaveResult save(GameSession game) {
            savedGames.add(game.copy());
            games.put(game.gameId(), game.copy());
            return SaveResult.ok();
        }

        @Override
        public GameSession load(UUID gameId) {
            GameSession game = games.get(gameId);
            if (game == null) {
                throw new IllegalArgumentException("no saved game with id " + gameId);
            }
            return game.copy();
        }

        @Override
        public List<GameSummary> list() {
            List<GameSummary> summaries = new ArrayList<>();
            for (GameSession game : games.values()) {
                summaries.add(game.summary());
            }
            return summaries;
        }

        @Override
        public SaveResult saveBranch(ReplayBranch branch) {
            savedBranches.add(cloneBranch(branch));
            branches.put(branch.branchId(), cloneBranch(branch));
            return SaveResult.ok();
        }

        @Override
        public ReplayBranch loadBranch(UUID branchId) {
            ReplayBranch branch = branches.get(branchId);
            if (branch == null) {
                throw new IllegalArgumentException("no saved branch with id " + branchId);
            }
            return cloneBranch(branch);
        }

        private static ReplayBranch cloneBranch(ReplayBranch branch) {
            ReplayBranch copy = new ReplayBranch(branch.branchId(), branch.parentGameId(),
                    branch.sourcePly(), branch.base(), branch.base(), branch.currentEval());
            for (MoveRecord record : branch.moves()) {
                copy.append(record);
            }
            return copy;
        }
    }

    /** A repository whose saves always fail, to test a move that is played but not stored. */
    public static class FailingRepository extends RecordingRepository {
        @Override
        public SaveResult save(GameSession game) {
            return SaveResult.failed("disk full");
        }
    }

    public static RulesAdapter rules() {
        return new RulesAdapter();
    }

    /** Answers from a fixed FEN table (UNAVAILABLE for anything missing) and remembers every FEN it was asked. */
    public static class MapPredictor implements PredictionService.Classifier {
        private final Map<String, EvaluationResult> byFen = new HashMap<>();
        public final List<String> calls = new ArrayList<>();

        public MapPredictor put(String fen, EvaluationResult result) {
            byFen.put(fen, result);
            return this;
        }

        @Override
        public EvaluationResult classify(String fen) {
            calls.add(fen);
            return byFen.getOrDefault(fen, unavailable());
        }
    }
}
