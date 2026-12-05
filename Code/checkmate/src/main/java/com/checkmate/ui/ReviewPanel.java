package com.checkmate.ui;

import com.checkmate.model.ReviewSnapshot;

/** Common selection state and abstract rendering interface for the two review screens. */
public abstract class ReviewPanel {

    protected int selectedPly;

    public void selectPly(int ply) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    public abstract void render(ReviewSnapshot snapshot);
}
