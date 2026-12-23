package com.krikbuzz.innings;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface InningsRepository extends JpaRepository<Innings, Long> {
    Optional<Innings> findByMatchIdAndCycleAndNumber(String matchId, int cycle, int number);

    List<Innings> findByMatchIdAndCycleOrderByNumber(String matchId, int cycle);

    // The database cascades this to balls and cards.
    @Modifying
    @Query("delete from Innings i where i.completedAt < :cutoff")
    int deleteCompletedBefore(Instant cutoff);
}
