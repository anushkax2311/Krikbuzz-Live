package com.krikbuzz.ai;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface SummaryRepository extends JpaRepository<Summary, Long> {
    List<Summary> findTop6ByMatchIdOrderByInningsIdDesc(String matchId);
}
