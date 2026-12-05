package com.checkmate.ui;

import com.checkmate.application.HistoryService;
import com.checkmate.application.ReplayService;
import com.checkmate.model.GameSummary;
import com.checkmate.model.Move;
import com.checkmate.model.Position;
import com.checkmate.model.ReviewSnapshot;
import java.util.List;
import java.util.UUID;

/** Handles history selection and replay actions through the application services. */
public class ReviewController {

    private HistoryService history;
    private ReplayService replay;
    private HistoryView historyView;
    private ReviewView reviewView;

    public List<GameSummary> openHistory() {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    public ReviewSnapshot selectGame(UUID gameId) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    public ReviewSnapshot tryAlternative(UUID gameId, int ply) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    public ReviewSnapshot submitAlternative(UUID branchId, Move move) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    public Position returnToOriginal(UUID gameId, int ply) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }
}
