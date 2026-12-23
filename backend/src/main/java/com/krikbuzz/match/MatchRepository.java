package com.krikbuzz.match;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

interface MatchRepository extends JpaRepository<Match, String> {

    /** SKIP LOCKED: if another instance is already bowling this ball, do nothing. */
    @Query(value = "select * from matches where id = :id and status = 'LIVE' and next_ball_at <= :now "
            + "for update skip locked", nativeQuery = true)
    Optional<Match> claimDue(String id, Instant now);

    /** Shared: predictions do not block each other, only the writing of balls. */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select m from Match m where m.id = :id")
    Optional<Match> lockSharedById(String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Match m where m.id = :id")
    Optional<Match> lockById(String id);
}
