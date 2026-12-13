package com.checkmate.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.checkmate.Fixtures;
import com.checkmate.model.EvaluationResult;
import com.checkmate.model.GameSession;
import com.checkmate.model.Move;
import com.checkmate.model.MoveRecord;
import com.checkmate.model.Position;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Test 2.2.2.1: recording moves, saving them and finding the flagged ones.
 * Test 2.2.2.2: opening history for the game that is still being played.
 * Test 2.2.2.3: a save that fails.
 */
class HistoryServiceTest {

    private Fixtures.RecordingRepository repository;
    private HistoryService history;
    private GameSession live;
    private List<String> g2Before;

    @BeforeEach
    void setUp() {
        repository = new Fixtures.RecordingRepository();
        GameSession g2 = Fixtures.game2();
        g2Before = Fixtures.describe(g2.copy().moves());
        repository.games.put(Fixtures.G2, g2);

        history = new HistoryService(repository);
        live = Fixtures.emptyGame(Fixtures.G1);
        history.register(live);
    }

    @Test
    @DisplayName("Test 2.2.2.1 - HistoryService::recordAccepted and findGameChanging")
    void recordG1AndQueryFlaggedPlies() {
        assertEquals(List.of(), plies(history.findGameChanging(Fixtures.G1)));

        record(Fixtures.E2E4, Fixtures.p0(), Fixtures.p1(), Fixtures.white(), Fixtures.black());
        assertEquals(List.of(1), plies(history.findGameChanging(Fixtures.G1)));

        record(Fixtures.E7E5, Fixtures.p1(), Fixtures.p2(), Fixtures.black(), Fixtures.black());
        assertEquals(List.of(1), plies(history.findGameChanging(Fixtures.G1)));

        record(Fixtures.G1F3, Fixtures.p2(), Fixtures.p3(), Fixtures.black(), Fixtures.white());
        assertEquals(List.of(1, 3), plies(history.findGameChanging(Fixtures.G1)));

        // One save per accepted move, holding 1, 2 and then 3 records.
        assertEquals(3, repository.savedGames.size());
        assertEquals(List.of(1, 2, 3), repository.savedGames.stream().map(GameSession::plyCount).toList());

        // The last save has to match the G1 fixture, field by field.
        assertEquals(expectedG1(), Fixtures.describe(repository.savedGames.get(2).moves()));
        // The earlier saves were copies, so they still only hold what was known at that moment.
        assertEquals(expectedG1().subList(0, 1), Fixtures.describe(repository.savedGames.get(0).moves()));
        assertEquals(expectedG1().subList(0, 2), Fixtures.describe(repository.savedGames.get(1).moves()));

        // Saved flags: true, false, true.
        List<Boolean> savedFlags = repository.savedGames.get(2).moves().stream()
                .map(MoveRecord::gameChanging).toList();
        assertEquals(List.of(true, false, true), savedFlags);
    }

    @Test
    @DisplayName("Test 2.2.2.1 - recording G1 leaves the preloaded G2 alone")
    void otherGameIsLeftAlone() {
        record(Fixtures.E2E4, Fixtures.p0(), Fixtures.p1(), Fixtures.white(), Fixtures.black());
        record(Fixtures.E7E5, Fixtures.p1(), Fixtures.p2(), Fixtures.black(), Fixtures.black());

        assertEquals(List.of(), plies(history.findGameChanging(Fixtures.G2)));
        assertEquals(g2Before, Fixtures.describe(history.session(Fixtures.G2).moves()));
        assertEquals(g2Before, Fixtures.describe(repository.games.get(Fixtures.G2).moves()));
        assertEquals(1, repository.games.get(Fixtures.G2).plyCount());
    }

    @Test
    @DisplayName("Test 2.2.2.2 - HistoryService::loadHistory returns the game that is still being played")
    void openingHistoryDoesNotReplaceTheLiveGame() {
        record(Fixtures.E2E4, Fixtures.p0(), Fixtures.p1(), Fixtures.white(), Fixtures.black());

        // The History tab opens the newest game, which can be the one still being played.
        GameSession opened = history.loadHistory(Fixtures.G1);
        assertSame(live, opened, "the running game itself must come back, not a copy read from disk");

        // The game carries on, and the next move has to land in that same game object.
        record(Fixtures.E7E5, Fixtures.p1(), Fixtures.p2(), Fixtures.black(), Fixtures.black());
        assertEquals(2, live.plyCount());
        assertEquals(2, history.session(Fixtures.G1).plyCount());
        assertEquals(2, repository.savedGames.get(repository.savedGames.size() - 1).plyCount());
    }

    @Test
    @DisplayName("Test 2.2.2.3 - HistoryService::recordAccepted reports a failed save and keeps the move")
    void saveFailureIsReported() {
        Fixtures.FailingRepository failing = new Fixtures.FailingRepository();
        HistoryService service = new HistoryService(failing);
        service.register(Fixtures.emptyGame(Fixtures.G1));

        service.recordAccepted(Fixtures.G1, Fixtures.E2E4, Fixtures.p0(), Fixtures.p1(),
                Fixtures.white(), Fixtures.black());

        assertFalse(service.lastSave().saved());
        assertEquals("disk full", service.lastSave().error());
        assertEquals(1, service.session(Fixtures.G1).plyCount());
    }

    private void record(Move move, Position before, Position after,
                        EvaluationResult prior, EvaluationResult next) {
        history.recordAccepted(Fixtures.G1, move, before, after, prior, next);
    }

    private static List<Integer> plies(List<MoveRecord> records) {
        return records.stream().map(MoveRecord::ply).toList();
    }

    /** G1 as the design document lists it, written out by hand (not built by the production code). */
    private static List<String> expectedG1() {
        String p0 = Fixtures.P0_FEN;
        String p1 = Fixtures.P1_FEN;
        String p2 = Fixtures.P2_FEN;
        String p3 = Fixtures.P3_FEN;
        String ok = "OK/";
        String v = "/toy-v1";
        return List.of(
                "1 e2e4 | " + p0 + " [] -> " + p1 + " [" + p0 + "] | " + ok + "WHITE" + v
                        + " -> " + ok + "BLACK" + v + " | flag=true",
                "2 e7e5 | " + p1 + " [" + p0 + "] -> " + p2 + " [" + p0 + ", " + p1 + "] | "
                        + ok + "BLACK" + v + " -> " + ok + "BLACK" + v + " | flag=false",
                "3 g1f3 | " + p2 + " [" + p0 + ", " + p1 + "] -> " + p3 + " [" + p0 + ", " + p1 + ", " + p2
                        + "] | " + ok + "BLACK" + v + " -> " + ok + "WHITE" + v + " | flag=true");
    }
}
