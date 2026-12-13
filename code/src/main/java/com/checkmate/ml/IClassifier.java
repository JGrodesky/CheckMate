package com.checkmate.ml;

import com.checkmate.model.Advantage;
import java.util.List;

/** Common interface for position classifiers (Figure C1). */
public interface IClassifier {

    void fit(List<PositionFen> positions);

    /** Says who is ahead in the position: WHITE, NEUTRAL or BLACK. */
    Advantage evaluate(PositionFen position);
}
