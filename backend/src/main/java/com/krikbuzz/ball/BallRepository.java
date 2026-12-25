package com.krikbuzz.ball;

import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface BallRepository extends JpaRepository<Ball, Long> {
    boolean existsByMatchIdAndCycleAndInningsNoAndOverNo(String matchId, int cycle, int inningsNo, int overNo);

    @Query("""
            select coalesce(sum(b.batRuns + b.wideRuns + b.noBallRuns + b.byeRuns + b.legByeRuns), 0)
            from Ball b
            where b.matchId = :matchId and b.cycle = :cycle and b.inningsNo = :inningsNo and b.overNo = :overNo
            """)
    long runsInOver(String matchId, int cycle, int inningsNo, int overNo);

    List<Ball> findByMatchIdAndSeqGreaterThanOrderBySeq(String matchId, long seq);

    List<Ball> findByMatchIdAndCycleAndInningsNoOrderBySeq(String matchId, int cycle, int inningsNo);

    List<Ball> findByMatchIdAndSeqIn(String matchId, List<Long> seqs);

    @Query("""
            select new com.krikbuzz.ball.OverTotal(b.overNo,
                   sum(b.batRuns + b.wideRuns + b.noBallRuns + b.byeRuns + b.legByeRuns), count(b.wicket))
            from Ball b where b.inningsId = :inningsId group by b.overNo order by b.overNo
            """)
    List<OverTotal> overTotals(long inningsId);

    List<Ball> findByMatchIdAndSeqGreaterThanOrderBySeq(String matchId, long seq, Limit limit);

    @Modifying
    @Query("update Ball b set b.commentary = :text where b.matchId = :matchId and b.seq = :seq")
    void updateCommentary(String matchId, long seq, String text);
}
