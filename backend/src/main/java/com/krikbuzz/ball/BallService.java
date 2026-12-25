package com.krikbuzz.ball;

import com.krikbuzz.match.MatchService;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BallService {

    private final BallRepository balls;
    private final MatchService matches;
    private final ApplicationEventPublisher events;

    BallService(BallRepository balls, MatchService matches, ApplicationEventPublisher events) {
        this.balls = balls;
        this.matches = matches;
        this.events = events;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void save(NewBall b) {
        var names = matches.playerNames();
        String line = TemplateCommentary.line(names.get(b.before().bowlerId()),
                names.get(b.before().strikerId()), b.delivery());
        balls.save(new Ball(b, line));
        events.publishEvent(new BallRecorded(b.matchId(), b.seq()));
    }

    @Transactional(readOnly = true)
    public List<BallFrame> since(String matchId, long seq) {
        matches.require(matchId);
        var names = matches.playerNames();
        return balls.findByMatchIdAndSeqGreaterThanOrderBySeq(matchId, seq).stream()
                .map(b -> frame(b, names))
                .toList();
    }

    /** Up to {@code limit} balls after {@code seq}, for streaming in pages. */
    @Transactional(readOnly = true)
    public List<BallFrame> page(String matchId, long seq, int limit) {
        var names = matches.playerNames();
        return balls.findByMatchIdAndSeqGreaterThanOrderBySeq(matchId, seq, Limit.of(limit)).stream()
                .map(b -> frame(b, names))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BallFrame> tail(String matchId, int count) {
        long last = matches.require(matchId).lastSeq();
        return since(matchId, Math.max(0, last - count));
    }

    @Transactional(readOnly = true)
    public java.util.Optional<BallFrame> latest(String matchId) {
        long last = matches.require(matchId).lastSeq();
        return since(matchId, Math.max(0, last - 1)).stream().reduce((a, b) -> b);
    }

    /** Replaces the template line with an AI one. The cricket data of a ball never changes. */
    @Transactional
    public void updateCommentary(String matchId, long seq, String text) {
        balls.updateCommentary(matchId, seq, text);
    }

    public boolean overStarted(String matchId, int cycle, int innings, int over) {
        return balls.existsByMatchIdAndCycleAndInningsNoAndOverNo(matchId, cycle, innings, over);
    }

    public int runsInOver(String matchId, int cycle, int innings, int over) {
        return Math.toIntExact(balls.runsInOver(matchId, cycle, innings, over));
    }

    @Transactional(readOnly = true)
    public List<BallFrame> ofInnings(String matchId, int cycle, int innings) {
        var names = matches.playerNames();
        return balls.findByMatchIdAndCycleAndInningsNoOrderBySeq(matchId, cycle, innings).stream()
                .map(b -> frame(b, names)).toList();
    }

    /** Database ids by sequence number. */
    public Map<Long, Long> ids(String matchId, List<Long> seqs) {
        return balls.findByMatchIdAndSeqIn(matchId, seqs).stream().collect(Collectors.toMap(b -> b.seq, Ball::id));
    }

    public List<OverTotal> overTotals(long inningsId) {
        return balls.overTotals(inningsId);
    }

    private static BallFrame frame(Ball b, Map<Long, String> names) {
        var runs = new BallFrame.Runs(b.batRuns, b.wideRuns, b.noBallRuns, b.byeRuns, b.legByeRuns,
                b.batRuns + b.wideRuns + b.noBallRuns + b.byeRuns + b.legByeRuns);
        var wicket = b.wicket == null ? null
                : new BallFrame.Dismissal(b.wicket, player(b.dismissedId, names));
        var score = new BallFrame.Score(b.scoreRuns, b.scoreWickets, b.scoreLegalBalls, b.target);
        return new BallFrame("ball", b.seq, new BallFrame.Data(b.cycle, b.inningsNo, b.overNo, b.ballInOver,
                player(b.strikerId, names), player(b.nonStrikerId, names), player(b.bowlerId, names),
                runs, b.legal, wicket, score, b.commentary, b.createdAt));
    }

    private static BallFrame.PlayerRef player(long id, Map<Long, String> names) {
        return new BallFrame.PlayerRef(id, names.get(id));
    }
}
