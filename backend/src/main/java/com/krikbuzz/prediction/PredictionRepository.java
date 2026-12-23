package com.krikbuzz.prediction;

import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface PredictionRepository extends JpaRepository<Prediction, Long> {

    List<Prediction> findByMatchIdAndCycleAndInningsNoAndOverNoAndStatus(
            String matchId, int cycle, int inningsNo, int overNo, Prediction.Status status);

    List<Prediction> findByMatchIdAndCycleAndInningsNoAndStatus(
            String matchId, int cycle, int inningsNo, Prediction.Status status);

    List<Prediction> findByUserIdAndMatchIdOrderByIdDesc(long userId, String matchId, Limit limit);

    @Query("""
            select new com.krikbuzz.prediction.UserPoints(p.userId, sum(p.points),
                   sum(case when p.points = 10 then 1 else 0 end), count(p))
            from Prediction p
            where p.matchId = :matchId and p.status = com.krikbuzz.prediction.Prediction.Status.SCORED
            group by p.userId
            order by sum(p.points) desc, p.userId
            """)
    List<UserPoints> totals(String matchId, Limit limit);
}
