package com.checkmate.system;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.checkmate.Fixtures;
import com.checkmate.application.HistoryService;
import com.checkmate.application.PredictionService;
import com.checkmate.application.ReplayService;
import com.checkmate.application.RulesAdapter;
import com.checkmate.data.MatchRepository;
import com.checkmate.model.Advantage;
import com.checkmate.model.GameSession;
import com.checkmate.model.Position;
import com.checkmate.model.ReplayBranch;
import com.checkmate.model.ReviewSnapshot;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Test 3.3.2: try a different move in a saved game, go back to the original and make sure the saved
 * game was never touched.
 *
 * The check that matters most is that the original file is byte for byte the same afterwards. That
 * is what shows a branch cannot be written into, or share objects with, the game being studied.
 */
class AlternativeLineSystemTest {

    @TempDir
    Path root;

    @Test
    @DisplayName("Test 3.3.2 - try d2d4 and d7d5 at ply 1, return, reopen G1")
    void alternativeLineLeavesTheSavedGameUntouched() throws IOException {
        // Saved toy G1, written by the repository exactly as a real game would be.
        MatchRepository writer = new MatchRepository(root);
        writer.save(Fixtures.game1());
        byte[] g1Bytes = Files.readAllBytes(writer.gamePath(Fixtures.G1));

        // The application starts fresh and opens G1 from history.
        RulesAdapter rules = new RulesAdapter();
        Fixtures.MapPredictor table = new Fixtures.MapPredictor()
                .put(Fixtures.A1_FEN, Fixtures.white())
                .put(Fixtures.A2_FEN, Fixtures.black());
        PredictionService predictor = Fixtures.service(table);
        MatchRepository repository = new MatchRepository(root);
        HistoryService history = new HistoryService(repository);
        ReplayService replay = new ReplayService(predictor, rules, repository);

        GameSession g1 = history.loadHistory(Fixtures.G1);
        List<String> g1Before = Fixtures.describe(g1.copy().moves());
        assertEquals(List.of(1, 3), history.findGameChanging(Fixtures.G1).stream()
                .map(record -> record.ply()).toList());

        // "Try alternative" on the flagged ply 1.
        ReplayBranch branch = replay.createBranch(g1, 1);
        assertEquals(Fixtures.G1, branch.parentGameId());
        assertEquals(1, branch.sourcePly());
        assertEquals(Fixtures.P0_FEN, branch.base().fen());
        assertEquals(List.of(), branch.base().prefixFens());
        assertEquals(Advantage.WHITE, branch.currentEval().label());

        ReviewSnapshot afterFirst = replay.playAlternative(branch.branchId(), Fixtures.D2D4);
        assertEquals(Fixtures.A1_FEN, afterFirst.position().fen());
        assertEquals(List.of(Fixtures.P0_FEN), afterFirst.position().prefixFens());

        ReviewSnapshot afterSecond = replay.playAlternative(branch.branchId(), Fixtures.D7D5);
        assertEquals(Fixtures.A2_FEN, afterSecond.position().fen());
        assertEquals(List.of(Fixtures.P0_FEN, Fixtures.A1_FEN), afterSecond.position().prefixFens());

        // Two new evaluations, kept in the branch only.
        assertEquals(2, afterSecond.moves().size());
        assertEquals(List.of("d2d4", "d7d5"),
                afterSecond.moves().stream().map(record -> record.move().coordinates()).toList());
        assertEquals(Advantage.WHITE, afterSecond.moves().get(0).afterEval().label());
        assertEquals(Advantage.BLACK, afterSecond.moves().get(1).afterEval().label());
        assertEquals(afterSecond.originalGameId(), Fixtures.G1);

        // The branch has a file of its own, apart from the game.
        assertNotEquals(repository.gamePath(Fixtures.G1), repository.branchPath(branch.branchId()));
        assertTrue(Files.exists(repository.branchPath(branch.branchId())));
        ReplayBranch savedBranch = new MatchRepository(root).loadBranch(branch.branchId());
        assertEquals(Fixtures.G1, savedBranch.parentGameId());
        assertEquals(List.of("d2d4", "d7d5"),
                savedBranch.moves().stream().map(record -> record.move().coordinates()).toList());

        // "Return to original" puts ply 1 back, with the history that came with it.
        Position restored = replay.returnToOriginal(Fixtures.G1, 1);
        assertEquals(Fixtures.P1_FEN, restored.fen());
        assertEquals(List.of(Fixtures.P0_FEN), restored.prefixFens());

        // G1 itself: the file, the object that was in memory and a fresh reload all still agree.
        assertArrayEquals(g1Bytes, Files.readAllBytes(repository.gamePath(Fixtures.G1)));
        assertEquals(g1Before, Fixtures.describe(g1.moves()));
        GameSession reloaded = new HistoryService(new MatchRepository(root)).loadHistory(Fixtures.G1);
        assertEquals(g1Before, Fixtures.describe(reloaded.moves()));
        assertEquals(List.of("e2e4", "e7e5", "g1f3"),
                reloaded.moves().stream().map(record -> record.move().coordinates()).toList());
        assertEquals(List.of(true, false, true),
                reloaded.moves().stream().map(record -> record.gameChanging()).toList());
    }
}
