package com.krikbuzz.prediction;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class BucketTest {

    @Test
    void boundaries() {
        assertThat(Bucket.forRuns(5)).isEqualTo(Bucket.LOW);
        assertThat(Bucket.forRuns(6)).isEqualTo(Bucket.MEDIUM);
        assertThat(Bucket.forRuns(10)).isEqualTo(Bucket.MEDIUM);
        assertThat(Bucket.forRuns(11)).isEqualTo(Bucket.HIGH);
    }

    @Test
    void exactAdjacentAndFar() {
        assertThat(Bucket.LOW.points(3)).isEqualTo(10);
        assertThat(Bucket.LOW.points(8)).isEqualTo(3);
        assertThat(Bucket.LOW.points(14)).isZero();
        assertThat(Bucket.MEDIUM.points(2)).isEqualTo(3);
        assertThat(Bucket.MEDIUM.points(12)).isEqualTo(3);
        assertThat(Bucket.HIGH.points(0)).isZero();
    }
}
