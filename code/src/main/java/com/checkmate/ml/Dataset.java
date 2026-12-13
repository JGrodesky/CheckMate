package com.checkmate.ml;

import java.util.ArrayList;
import java.util.Collections;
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

    /**
     * Draws size() positions with replacement, the same number from each label that occurs (WHITE,
     * NEUTRAL, BLACK), so a rare label is as common in the sample as a frequent one. If size() is not
     * a multiple of the number of labels present, the sample is a few rows shorter.
     */
    public static List<PositionFen> balancedBootstrap() {
        int n = rows.size();
        if (n == 0) {
            throw new IllegalArgumentException("Dataset is empty");
        }
        List<List<PositionFen>> byLabel = new ArrayList<>();
        for (int c = 0; c < 3; c++) {
            byLabel.add(new ArrayList<>());
        }
        for (PositionFen p : rows) {
            if (p.getLabel() >= 0 && p.getLabel() < 3) {
                byLabel.get(p.getLabel()).add(p);
            }
        }
        byLabel.removeIf(List::isEmpty);
        if (byLabel.isEmpty()) {
            throw new IllegalArgumentException("Dataset has no labelled rows");
        }
        int each = n / byLabel.size();
        List<PositionFen> sample = new ArrayList<>(each * byLabel.size());
        for (List<PositionFen> group : byLabel) {
            for (int i = 0; i < each; i++) {
                sample.add(group.get(rng.nextInt(group.size())));
            }
        }
        Collections.shuffle(sample, rng);
        return sample;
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
