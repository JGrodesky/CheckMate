package com.checkmate.ml;

import com.checkmate.model.Advantage;
import java.util.List;

/**
 * Random Forest classifier: grows trees on bootstrap samples and combines their results
 * (Figure C1).
 */
public class RandomForest implements IClassifier {

    private int nEstimators;
    private int maxFeatures;
    // TODO: Figure C1 shows List<TreeModel>, which is not defined; DecisionTree used for now.
    private List<DecisionTree> trees;
    private Dataset dataset;

    @Override
    public void fit(List<PositionFen> positions) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    @Override
    public Advantage evaluate(PositionFen position) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    public DecisionTree growTree(List<PositionFen> positions) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }
}
