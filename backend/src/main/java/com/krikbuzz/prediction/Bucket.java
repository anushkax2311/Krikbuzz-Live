package com.krikbuzz.prediction;

import java.util.Arrays;

/** Runs in an over. Declared in ascending order, so neighbours are adjacent. */
public enum Bucket {
    LOW("0-5"), MEDIUM("6-10"), HIGH("11+");

    private final String label;

    Bucket(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static Bucket fromLabel(String label) {
        return Arrays.stream(values()).filter(b -> b.label.equals(label)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown bucket " + label));
    }

    public static Bucket forRuns(int runs) {
        return runs <= 5 ? LOW : runs <= 10 ? MEDIUM : HIGH;
    }

    /** Exact 10, adjacent 3, otherwise 0. */
    public int points(int runs) {
        int distance = Math.abs(ordinal() - forRuns(runs).ordinal());
        return distance == 0 ? 10 : distance == 1 ? 3 : 0;
    }
}
