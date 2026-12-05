package com.checkmate.ml;

import java.util.List;

/** Training and testing positions read from the Chess Evaluations CSV. */
public class Dataset {

    private String dataPath;

    public PositionFen getItem(int index) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    // TODO: the next two signatures were read from a low-resolution Figure C1 (it appears to show
    // bootstrap(PositionFen): PositionFen and an operation returning the training
    // List<PositionFen>). Please confirm names and types.
    public List<PositionFen> bootstrap() {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    public List<PositionFen> sample() {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }
}
