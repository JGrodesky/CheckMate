package com.checkmate.ml;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The one set of labelled training positions, held statically. */
public final class Dataset {

    private static List<PositionFen> rows = List.of();
    private static Random rng = new Random(0);

    private Dataset() {
    }

    /** Replaces the training positions and restarts bootstrap sampling from the given seed. */
    public static void init(List<PositionFen> positions, long seed) {
        rows = List.copyOf(positions);
        rng = new Random(seed);
    }

    public static int size() {
        return rows.size();
    }

    public static PositionFen getItem(int index) {
        return rows.get(index);
    }

    /** Draws size() positions uniformly with replacement. */
    public static List<PositionFen> bootstrap() {
        int n = rows.size();
        if (n == 0) {
            throw new IllegalArgumentException("Dataset is empty");
        }
        List<PositionFen> sample = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            sample.add(rows.get(rng.nextInt(n)));
        }
        return sample;
    }
}
