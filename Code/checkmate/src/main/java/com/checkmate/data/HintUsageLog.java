package com.checkmate.data;

import com.checkmate.model.HintEvent;
import java.util.List;
import java.util.UUID;

/** Records each hint request for usability analysis. */
public class HintUsageLog {

    private List<HintEvent> events;

    public void record(UUID sessionId, String positionId, int count) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }
}
