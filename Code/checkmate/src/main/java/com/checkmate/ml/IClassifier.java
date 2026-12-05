package com.checkmate.ml;

import com.checkmate.model.Advantage;
import java.util.List;

/** Common interface for position classifiers (Figure C1). */
public interface IClassifier {

    void fit(List<PositionFen> positions);

    // TODO: Figure C1 shows the return type as "Evaluation", which is not defined anywhere;
    // Advantage (WHITE / NEUTRAL / BLACK) is used until the team settles it.
    Advantage evaluate(PositionFen position);
}
