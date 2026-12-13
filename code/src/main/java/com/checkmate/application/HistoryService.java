package com.checkmate.application;

import com.checkmate.data.MatchRepository;
import com.checkmate.model.EvaluationResult;
import com.checkmate.model.GameSession;
import com.checkmate.model.GameSummary;
import com.checkmate.model.Move;
import com.checkmate.model.MoveRecord;
import com.checkmate.model.Position;
import com.checkmate.model.SaveResult;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Keeps the match history: records each accepted move, saves the game and finds the flagged moves.
 *
 * Games being played right now live in memory. A saved game is read through the repository the
 * first time it is opened and then kept, so the review screen does not re-read the file on every
 * click. Opening history never asks the classifier anything; every evaluation on screen was stored
 * together with its move.
 */
public class HistoryService {

    /** Longest custom name a game can have. */
    public static final int MAX_TITLE = 60;

    private final MatchRepository repository;
    private final Map<UUID, GameSession> sessions = new HashMap<>();
    private SaveResult lastSave = SaveResult.ok();

    public HistoryService(MatchRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    /** Lets this service know about a game that was just started. GameService calls it. */
    public void register(GameSession game) {
        sessions.put(game.gameId(), game);
    }

    /** @throws IllegalArgumentException if the running app does not know this id */
    public GameSession session(UUID gameId) {
        GameSession game = sessions.get(gameId);
        if (game == null) {
            throw new IllegalArgumentException("Unknown game " + gameId);
        }
        return game;
    }

    /**
     * Adds one accepted move to the game and saves it.
     *
     * The record holds the evaluation before and after the move, which is what the review screen
     * needs to explain a swing later on.
     */
    public MoveRecord recordAccepted(UUID gameId, Move move, Position before, Position after,
                                     EvaluationResult prior, EvaluationResult next) {
        GameSession game = session(gameId);
        MoveRecord record = MoveRecord.create(game.plyCount() + 1, move, before, after, prior, next);
        game.append(record);
        game.setCurrentEvaluation(next);
        lastSave = repository.save(game);
        return record;
    }

    /** Saves a game and says whether it reached the disk. */
    public SaveResult save(UUID gameId) {
        lastSave = repository.save(session(gameId));
        return lastSave;
    }

    /** What happened on the most recent save, so the UI can warn that a move was not stored. */
    public SaveResult lastSave() {
        return lastSave;
    }

    /**
     * Renames a saved game.
     *
     * The text is trimmed and cut to {@value #MAX_TITLE} characters so a pasted paragraph cannot
     * wreck the sidebar. Blank text removes the custom name and brings back the automatic
     * "Game 3a3a5e57" label.
     *
     * @return the title now stored, or null if the game is back to its automatic name
     */
    public String rename(UUID gameId, String title) {
        GameSession game = loadHistory(gameId);
        String cleaned = title == null ? "" : title.trim();
        if (cleaned.length() > MAX_TITLE) {
            cleaned = cleaned.substring(0, MAX_TITLE).trim();
        }
        game.setTitle(cleaned);
        lastSave = repository.save(game);
        return game.title();
    }

    /** All saved games, newest first. */
    public List<GameSummary> listGames() {
        return repository.list();
    }

    /**
     * Deletes one saved game together with its branches, and forgets the copy held in memory so
     * the board cannot be reopened after the game is gone.
     *
     * @return true if a saved game was removed
     */
    public boolean deleteGame(UUID gameId) {
        boolean removed = repository.delete(gameId);
        sessions.remove(gameId);
        return removed;
    }

    /**
     * Deletes every saved game and branch.
     *
     * @return how many games were removed
     */
    public int deleteAllGames() {
        int removed = repository.deleteAll();
        sessions.clear();
        return removed;
    }

    /**
     * Opens a game.
     *
     * If this service already knows the game it hands back that same object. This matters for a
     * game still in play: the copy in memory is the live one, and swapping it for whatever is on
     * disk would leave the board behind the moves that follow.
     *
     * @throws IllegalArgumentException if there is no such game
     * @throws IllegalStateException    if the file exists but is corrupt
     */
    public GameSession loadHistory(UUID gameId) {
        GameSession known = sessions.get(gameId);
        if (known != null) {
            return known;
        }
        GameSession game = repository.load(gameId);
        sessions.put(gameId, game);
        return game;
    }

    /** Every move where the predicted advantage flipped straight from one side to the other. */
    public List<MoveRecord> findGameChanging(UUID gameId) {
        GameSession game = loadHistory(gameId);
        List<MoveRecord> flagged = new ArrayList<>();
        for (MoveRecord record : game.moves()) {
            if (record.gameChanging()) {
                flagged.add(record);
            }
        }
        return flagged;
    }
}
