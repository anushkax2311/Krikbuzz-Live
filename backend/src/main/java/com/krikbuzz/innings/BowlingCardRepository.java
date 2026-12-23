package com.krikbuzz.innings;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface BowlingCardRepository extends JpaRepository<BowlingCard, Long> {
    Optional<BowlingCard> findByInningsIdAndPlayerId(long inningsId, long playerId);

    List<BowlingCard> findByInningsIdOrderById(long inningsId);
}
