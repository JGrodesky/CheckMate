package com.checkmate.application;

import com.checkmate.data.MatchRepository;
import com.checkmate.model.GameSession;
import com.checkmate.model.Move;
import com.checkmate.model.Position;
import com.checkmate.model.ReplayBranch;
import com.checkmate.model.ReviewSnapshot;
import java.util.Map;
import java.util.UUID;

/** Restores the before-position and evaluates legal alternatives without changing the original. */
public class ReplayService {

    private Map<UUID, ReplayBranch> branches;
    private PredictionService predictor;
    private RulesAdapter rules;
    private MatchRepository repository;

    public ReplayBranch createBranch(GameSession game, int sourcePly) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    public ReviewSnapshot playAlternative(UUID branchId, Move move) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    public Position returnToOriginal(UUID gameId, int ply) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }
}
