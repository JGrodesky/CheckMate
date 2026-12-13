package com.checkmate.data;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.checkmate.Fixtures;
import com.checkmate.model.GameSession;
import com.checkmate.model.GameSummary;
import com.checkmate.model.ReplayBranch;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Test 2.2.4.1: saving and loading, and keeping branch files apart from the original games.
 * Test 2.2.4.2: flags are rebuilt from the evaluations. Test 2.2.4.3: damaged and missing files.
 */
class MatchRepositoryTest {

    @TempDir
    Path root;

    @Test
    @DisplayName("Test 2.2.4.1 - MatchRepository::save, load and saveBranch")
    void gamesAndBranchSurviveAReloadAndStaySeparate() throws IOException {
        MatchRepository repository = new MatchRepository(root);
        GameSession g1 = Fixtures.game1();
        GameSession g2 = Fixtures.game2();
        ReplayBranch b1 = Fixtures.branch1();

        // What the files should contain, written out by hand from the document.
        List<String> expectedG1 = List.of(
                "1 e2e4 | " + Fixtures.P0_FEN + " [] -> " + Fixtures.P1_FEN + " [" + Fixtures.P0_FEN
                        + "] | OK/WHITE/toy-v1 -> OK/BLACK/toy-v1 | flag=true",
                "2 e7e5 | " + Fixtures.P1_FEN + " [" + Fixtures.P0_FEN + "] -> " + Fixtures.P2_FEN
                        + " [" + Fixtures.P0_FEN + ", " + Fixtures.P1_FEN + "] | OK/BLACK/toy-v1"
                        + " -> OK/BLACK/toy-v1 | flag=false",
                "3 g1f3 | " + Fixtures.P2_FEN + " [" + Fixtures.P0_FEN + ", " + Fixtures.P1_FEN + "] -> "
                        + Fixtures.P3_FEN + " [" + Fixtures.P0_FEN + ", " + Fixtures.P1_FEN + ", "
                        + Fixtures.P2_FEN + "] | OK/BLACK/toy-v1 -> OK/WHITE/toy-v1 | flag=true");
        List<String> expectedG2 = List.of(
                "1 d2d4 | " + Fixtures.P0_FEN + " [] -> " + Fixtures.A1_FEN + " [" + Fixtures.P0_FEN
                        + "] | OK/WHITE/toy-v1 -> OK/WHITE/toy-v1 | flag=false");

        assertTrue(repository.save(g1).saved());
        assertTrue(repository.save(g2).saved());

        // Bytes of both original files before the branch is saved.
        byte[] g1Before = Files.readAllBytes(repository.gamePath(Fixtures.G1));
        byte[] g2Before = Files.readAllBytes(repository.gamePath(Fixtures.G2));

        assertTrue(repository.saveBranch(b1).saved());

        assertArrayEquals(g1Before, Files.readAllBytes(repository.gamePath(Fixtures.G1)),
                "saving a branch must not rewrite G1");
        assertArrayEquals(g2Before, Files.readAllBytes(repository.gamePath(Fixtures.G2)),
                "saving a branch must not rewrite G2");
        assertNotEquals(repository.gamePath(Fixtures.G1), repository.branchPath(Fixtures.B1));
        assertTrue(Files.exists(repository.branchPath(Fixtures.B1)));

        // A fresh repository on the same folder reads everything back.
        MatchRepository fresh = new MatchRepository(root);
        GameSession reloadedG1 = fresh.load(Fixtures.G1);
        GameSession reloadedG2 = fresh.load(Fixtures.G2);
        assertEquals(expectedG1, Fixtures.describe(reloadedG1.moves()));
        assertEquals(expectedG2, Fixtures.describe(reloadedG2.moves()));
        assertEquals(Fixtures.P0_FEN, reloadedG1.startPosition().fen());
        assertEquals(List.of(), reloadedG1.startPosition().prefixFens());
        assertEquals(g1.status(), reloadedG1.status());
        assertEquals(g1.startTime(), reloadedG1.startTime());

        ReplayBranch reloadedB1 = fresh.loadBranch(Fixtures.B1);
        assertEquals(Fixtures.G1, reloadedB1.parentGameId());
        assertEquals(1, reloadedB1.sourcePly());
        assertEquals(Fixtures.describe(b1.moves()), Fixtures.describe(reloadedB1.moves()));
        assertEquals(Fixtures.A3_FEN, reloadedB1.current().fen());
        assertEquals(List.of(Fixtures.P0_FEN, Fixtures.A1_FEN, Fixtures.A2_FEN), reloadedB1.current().prefixFens());
    }

    @Test
    @DisplayName("Test 2.2.4.1 - the branch file decodes with the documented storage format")
    void branchFileMatchesTheDocumentedFormat() throws IOException {
        MatchRepository repository = new MatchRepository(root);
        repository.save(Fixtures.game1());
        repository.saveBranch(Fixtures.branch1());

        // Read the raw file with the JSON parser, not with the repository's own loader.
        String text = Files.readString(repository.branchPath(Fixtures.B1));
        Map<String, Object> file = Json.object(Json.parse(text));

        assertEquals("checkmate-branch/1", Json.string(file, "format"));
        assertEquals(Fixtures.B1.toString(), Json.string(file, "branchId"));
        assertEquals(Fixtures.G1.toString(), Json.string(file, "parentGameId"));
        assertEquals(1, Json.integer(file, "sourcePly"));
        assertEquals(Fixtures.P0_FEN, Json.string(Json.object(file.get("base")), "fen"));
        assertEquals(Fixtures.A3_FEN, Json.string(Json.object(file.get("current")), "fen"));

        List<Object> moves = Json.array(file.get("moves"));
        assertEquals(3, moves.size());
        String[] from = {"d2", "d7", "c1"};
        String[] to = {"d4", "d5", "f4"};
        String[] afterFen = {Fixtures.A1_FEN, Fixtures.A2_FEN, Fixtures.A3_FEN};
        boolean[] flags = {false, false, true};
        String[] afterLabel = {null, "BLACK", "WHITE"};
        String[] afterStatus = {"UNAVAILABLE", "OK", "OK"};
        for (int i = 0; i < 3; i++) {
            Map<String, Object> record = Json.object(moves.get(i));
            assertEquals(i + 1, Json.integer(record, "ply"));
            assertEquals(from[i], Json.string(Json.object(record.get("move")), "from"));
            assertEquals(to[i], Json.string(Json.object(record.get("move")), "to"));
            assertEquals(afterFen[i], Json.string(Json.object(record.get("after")), "fen"));
            assertEquals(flags[i], Json.bool(record, "gameChanging"));
            Map<String, Object> afterEval = Json.object(record.get("afterEval"));
            assertEquals(afterStatus[i], Json.string(afterEval, "status"));
            assertEquals(afterLabel[i], afterEval.get("label"));
            assertEquals("toy-v1", Json.string(afterEval, "modelVersion"));
        }
        // The third move's prefix list is P0, A1, A2 in that order.
        Map<String, Object> thirdAfter = Json.object(Json.object(moves.get(2)).get("after"));
        assertEquals(List.of(Fixtures.P0_FEN, Fixtures.A1_FEN, Fixtures.A2_FEN), Json.array(thirdAfter.get("prefixFens")));
    }

    @Test
    @DisplayName("Test 2.2.4.2 - MatchRepository::load rebuilds the flags from the evaluations")
    void storedFlagIsRebuiltFromTheEvaluations() throws IOException {
        MatchRepository repository = new MatchRepository(root);
        repository.save(Fixtures.game1());

        // Turn the flag of ply 2 (BLACK to BLACK) on by hand and load the game again.
        String text = Files.readString(repository.gamePath(Fixtures.G1));
        int ply2 = text.indexOf("\"ply\": 2");
        int flag = text.indexOf("\"gameChanging\": false", ply2);
        String edited = text.substring(0, flag) + "\"gameChanging\": true"
                + text.substring(flag + "\"gameChanging\": false".length());
        Files.writeString(repository.gamePath(Fixtures.G1), edited);

        GameSession loaded = repository.load(Fixtures.G1);
        assertEquals(List.of(true, false, true),
                loaded.moves().stream().map(record -> record.gameChanging()).toList());
    }

    @Test
    @DisplayName("Test 2.2.4.3 - MatchRepository::list skips unreadable files")
    void listSkipsUnreadableFiles() throws IOException {
        MatchRepository repository = new MatchRepository(root);
        repository.save(Fixtures.game1());
        repository.save(Fixtures.game2());
        Files.writeString(root.resolve("games").resolve("broken.json"), "{not json");

        List<GameSummary> summaries = repository.list();
        assertEquals(2, summaries.size());
        assertEquals(List.of(1, 3), summaries.stream().map(GameSummary::plyCount).sorted().toList());
    }

    @Test
    @DisplayName("Test 2.2.4.3 - MatchRepository::load tells a missing game from a corrupt one")
    void missingAndCorruptGamesAreReported() throws IOException {
        MatchRepository repository = new MatchRepository(root);
        assertThrows(IllegalArgumentException.class, () -> repository.load(Fixtures.G1));

        repository.save(Fixtures.game1());
        Files.writeString(repository.gamePath(Fixtures.G1), "{\"format\":\"checkmate-game/1\"}");
        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> repository.load(Fixtures.G1));
        assertTrue(failure.getMessage().contains("corrupt"));
    }
}
