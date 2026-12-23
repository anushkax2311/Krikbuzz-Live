package com.krikbuzz.ai;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface CommentaryRepository extends JpaRepository<Commentary, Long> {
    List<Commentary> findByMatchIdAndSeqBetween(String matchId, long from, long to);
}
