package com.example.naval.sim;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Deterministic random source backed by {@link SplittableRandom} with an explicit seed.
 */
public final class SeededRng {
    private final long initialSeed;
    private final SplittableRandom random;

    /** Recreates the decision stream after two fleets and the completed decisions. */
    public static SeededRng decisions(long seed, int completed) {
        SeededRng root = new SeededRng(seed);
        root.split();
        root.split();
        for (int i = 0; i < completed; i++) root.split();
        return root;
    }

    public SeededRng(long seed) {
        this.initialSeed = seed;
        this.random = new SplittableRandom(seed);
    }

    public long getInitialSeed() {
        return initialSeed;
    }

    public int nextInt(int bound) {
        return random.nextInt(bound);
    }

    public boolean nextBoolean() {
        return random.nextBoolean();
    }

    /**
     * Shuffles a new list copy deterministically without mutating the input list.
     *
     * @param source source elements
     * @param <T> element type
     * @return shuffled list
     */
    public <T> List<T> shuffledCopy(List<T> source) {
        List<T> copy = new ArrayList<>(source);
        for (int i = copy.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            Collections.swap(copy, i, j);
        }
        return Collections.unmodifiableList(copy);
    }

    /**
     * Derives an independent child {@link SeededRng} deterministically.
     *
     * @return child seeded generator
     */
    public SeededRng split() {
        return new SeededRng(random.nextLong());
    }
}
