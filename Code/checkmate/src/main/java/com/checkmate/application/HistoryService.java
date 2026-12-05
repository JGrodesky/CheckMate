package com.checkmate.application;

import com.checkmate.data.MatchRepository;
import com.checkmate.model.EvaluationResult;
import com.checkmate.model.GameSession;
import com.checkmate.model.GameSummary;
import com.checkmate.model.Move;
import com.checkmate.model.MoveRecord;
import com.checkmate.model.Position;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Records accepted moves, saves the original game and finds flagged moves. */
public class HistoryService {

    private MatchRepository repository;
    private Map<UUID, GameSession> sessions;

    public MoveRecord recordAccepted(UUID gameId, Move move, Position before, Position after,
                                     EvaluationResult prior, EvaluationResult next) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    public List<GameSummary> listGames() {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    public GameSession loadHistory(UUID gameId) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    public List<MoveRecord> findGameChanging(UUID gameId) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }
}
