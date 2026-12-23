package com.krikbuzz.ball;

/** Listen with @TransactionalEventListener so that nothing reacts before the ball is committed. */
public record BallRecorded(String matchId, long seq) {
}
