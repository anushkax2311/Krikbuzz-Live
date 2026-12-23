package com.krikbuzz.chat;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface ChatRepository extends JpaRepository<ChatMessage, Long> {
    List<ChatMessage> findTop50ByMatchIdOrderByIdDesc(String matchId);

    @Query("select m.sentiment, count(m) from ChatMessage m where m.matchId = :matchId and m.createdAt >= :since group by m.sentiment")
    List<Object[]> sentimentCounts(String matchId, Instant since);
}
