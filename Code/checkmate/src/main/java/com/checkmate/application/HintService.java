package com.checkmate.application;

import com.checkmate.data.HintUsageLog;
import com.checkmate.model.Move;
import com.checkmate.model.Position;
import java.util.List;
import java.util.UUID;

/** Shows legal moves without ranking them as the best moves. */
public class HintService {

    private RulesAdapter rules;
    private HintUsageLog usage;

    public List<Move> legalHints(UUID sessionId, Position position, int limit) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }
}
