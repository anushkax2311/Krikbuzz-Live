package com.krikbuzz.prediction;

import com.krikbuzz.ball.BallService;
import com.krikbuzz.common.ApiException;
import com.krikbuzz.match.MatchService;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Limit;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PredictionService {

    private final PredictionRepository predictions;
    private final MatchService matches;
    private final BallService balls;

    PredictionService(PredictionRepository predictions, MatchService matches, BallService balls) {
        this.predictions = predictions;
        this.matches = matches;
        this.balls = balls;
    }

    @Transactional
    public PredictionView place(long userId, String matchId, int innings, int over, Bucket bucket) {
        // Shared lock first: no ball can be written until we commit, so the check below cannot go stale.
        var match = matches.lockShared(matchId);
        boolean locked = innings < match.currentInnings()
                || balls.overStarted(matchId, match.cycle(), innings, over);
        if (locked) {
            throw new ApiException(HttpStatus.CONFLICT, "Predictions for this over are locked");
        }
        try {
            return predictions.saveAndFlush(
                    new Prediction(userId, matchId, match.cycle(), innings, over, bucket)).toView();
        } catch (DataIntegrityViolationException e) {
            throw new ApiException(HttpStatus.CONFLICT, "You have already predicted this over");
        }
    }

    /** Runs inside the ball's transaction, so an over and its scores are committed together. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void settleOver(String matchId, int cycle, int innings, int over) {
        int runs = balls.runsInOver(matchId, cycle, innings, over);
        predictions.findByMatchIdAndCycleAndInningsNoAndOverNoAndStatus(
                        matchId, cycle, innings, over, Prediction.Status.OPEN)
                .forEach(p -> p.score(runs));
    }

    /** Whatever is still open when an innings ends was for an over that never started. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void voidOpen(String matchId, int cycle, int innings) {
        predictions.findByMatchIdAndCycleAndInningsNoAndStatus(matchId, cycle, innings, Prediction.Status.OPEN)
                .forEach(Prediction::voidIt);
    }

    public List<PredictionView> mine(long userId, String matchId) {
        matches.require(matchId);
        return predictions.findByUserIdAndMatchIdOrderByIdDesc(userId, matchId, Limit.of(50)).stream()
                .map(Prediction::toView)
                .toList();
    }

    public List<UserPoints> totals(String matchId, int limit) {
        matches.require(matchId);
        return predictions.totals(matchId, Limit.of(limit));
    }
}
