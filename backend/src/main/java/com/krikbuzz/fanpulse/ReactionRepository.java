package com.krikbuzz.fanpulse;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface ReactionRepository extends JpaRepository<Reaction, Long> {

    @Query("select r from Reaction r where r.matchId = :matchId and r.createdAt >= :since")
    List<Reaction> since(String matchId, Instant since);
}
