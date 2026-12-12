package com.checkmate.ml;

import com.checkmate.model.Advantage;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Random Forest classifier: grows trees on bootstrap samples and combines their results
 * (Figure C1).
 */
public class RandomForest implements IClassifier {

    /** Model name stored with every evaluation; it also names the bundled model file. */
    public static final String VERSION = "rf-v1";

    private static final long SEED = 42;

    private final int nEstimators;
    private final int maxFeatures; // features tried per node; 0 means sqrt(number of features)
    private final boolean balanced; // each tree sees as many WHITE as NEUTRAL as BLACK rows
    private final Random rng;
    // TODO: Figure C1 shows List<TreeModel>, which is not defined; DecisionTree used for now.
    private final List<DecisionTree> trees = new ArrayList<>();

    public RandomForest() {
        this(100, 0, SEED);
    }

    RandomForest(int nEstimators, int maxFeatures, long seed) {
        this(nEstimators, maxFeatures, seed, false);
    }

    /** With balanced = true each tree is grown on a sample with the same number of rows of every label. */
    RandomForest(int nEstimators, int maxFeatures, long seed, boolean balanced) {
        this.nEstimators = nEstimators;
        this.maxFeatures = maxFeatures;
        this.balanced = balanced;
        this.rng = new Random(seed);
    }

    /** A forest of hand-built trees. */
    RandomForest(List<DecisionTree> trees) {
        this(trees.size(), 0, SEED);
        this.trees.addAll(trees);
    }

    /** Replaces the forest with nEstimators trees, each grown on a bootstrap sample. */
    @Override
    public void fit(List<PositionFen> positions) {
        Dataset.init(positions, rng.nextLong());
        trees.clear();
        for (int i = 0; i < nEstimators; i++) {
            growTree(balanced ? Dataset.balancedBootstrap() : Dataset.bootstrap());
        }
    }

    /**
     * How many trees vote for each class (WHITE, NEUTRAL, BLACK, in that order) on this position.
     * The votes add up to the number of trees.
     */
    public int[] votes(PositionFen position) {
        if (position == null) {
            throw new IllegalArgumentException("position is null");
        }
        if (trees.isEmpty()) {
            throw new IllegalStateException("forest has no trees");
        }
        int[] votes = new int[TreeNode.CLASSES];
        for (DecisionTree tree : trees) {
            votes[tree.evaluate(position).ordinal()]++;
        }
        return votes;
    }

    /** Majority vote of the trees; the lowest class index wins a tie. */
    @Override
    public Advantage evaluate(PositionFen position) {
        int[] votes = votes(position);
        int best = 0;
        for (int c = 1; c < votes.length; c++) {
            if (votes[c] > votes[best]) {
                best = c;
            }
        }
        return Advantage.values()[best];
    }

    /** Grows one tree on the given sample and adds it to the forest. */
    public DecisionTree growTree(List<PositionFen> sample) {
        if (sample == null || sample.isEmpty()) {
            throw new IllegalArgumentException("sample is empty");
        }
        int k = maxFeatures > 0 ? maxFeatures : Math.max(1, (int) Math.sqrt(PositionFen.FEATURES));
        DecisionTree tree = new DecisionTree(k, new Random(rng.nextLong()));
        tree.grow(sample);
        trees.add(tree);
        return tree;
    }

    public int treeCount() {
        return trees.size();
    }

    // ---- saving and loading -------------------------------------------------------------------
    // A compact binary file: header, tree count, then each tree in pre-order. An internal node is
    // 1, feature index, then the label to match (text) for a label feature or the threshold (double)
    // for a number feature; a leaf is 0 and its class. A loaded forest keeps only each leaf's
    // majority class, which is all evaluate() needs.

    private static final int MAGIC = 0x434D5246; // "CMRF"
    private static final int FORMAT = 2;

    public void save(Path file) throws IOException {
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(file)))) {
            out.writeInt(MAGIC);
            out.writeInt(FORMAT);
            out.writeInt(trees.size());
            for (DecisionTree tree : trees) {
                writeNode(out, tree.getRoot());
            }
        }
    }

    public static RandomForest load(Path file) throws IOException {
        try (InputStream stream = Files.newInputStream(file)) {
            return load(stream);
        }
    }

    public static RandomForest load(InputStream stream) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(stream))) {
            if (in.readInt() != MAGIC || in.readInt() != FORMAT) {
                throw new IOException("Not a Check-Mate forest file");
            }
            int count = in.readInt();
            List<DecisionTree> loaded = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                loaded.add(new DecisionTree(readNode(in)));
            }
            return new RandomForest(loaded);
        }
    }

    /**
     * Loads the one forest the app uses, from the file named by the system property
     * {@code checkmate.model} or, if that is not set, from the bundled resource {@code /rf-v1.model}.
     */
    public static RandomForest loadModel() throws IOException {
        String path = System.getProperty("checkmate.model");
        if (path != null) {
            return load(Path.of(path));
        }
        try (InputStream bundled = RandomForest.class.getResourceAsStream("/" + VERSION + ".model")) {
            if (bundled == null) {
                throw new FileNotFoundException(
                        "no trained model: set -Dcheckmate.model=<file> or bundle /" + VERSION + ".model");
            }
            return load(bundled);
        }
    }

    private static void writeNode(DataOutputStream out, TreeNode node) throws IOException {
        if (node.isLeaf()) {
            out.writeByte(0);
            out.writeByte((int) node.getValue());
        } else {
            out.writeByte(1);
            out.writeInt(node.getFeatureIndex());
            if (node.isNumeric()) {
                out.writeDouble(node.getThreshold());
            } else {
                out.writeUTF(node.getCategory());
            }
            writeNode(out, node.getLeft());
            writeNode(out, node.getRight());
        }
    }

    private static TreeNode readNode(DataInputStream in) throws IOException {
        if (in.readByte() == 0) {
            int cls = in.readByte();
            if (cls < 0 || cls >= TreeNode.CLASSES) {
                throw new IOException("Corrupt forest file: bad class " + cls);
            }
            double[] distribution = new double[TreeNode.CLASSES];
            distribution[cls] = 1;
            return TreeNode.leaf(distribution);
        }
        int feature = in.readInt();
        if (feature < 0 || feature >= PositionFen.FEATURES) {
            throw new IOException("Corrupt forest file: bad feature " + feature);
        }
        if (PositionFen.isNumeric(feature)) {
            double threshold = in.readDouble();
            return TreeNode.split(feature, threshold, readNode(in), readNode(in));
        }
        String category = in.readUTF();
        return TreeNode.split(feature, category, readNode(in), readNode(in));
    }
}
