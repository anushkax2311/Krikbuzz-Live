package com.krikbuzz.match;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface PlayerRepository extends JpaRepository<Player, Long> {
    List<Player> findByTeamIdOrderByBattingOrder(long teamId);
}
