package com.krikbuzz.innings;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface BattingCardRepository extends JpaRepository<BattingCard, Long> {
    Optional<BattingCard> findByInningsIdAndPlayerId(long inningsId, long playerId);

    List<BattingCard> findByInningsIdOrderById(long inningsId);
}
