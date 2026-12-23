package com.krikbuzz.scoreboard;

import com.krikbuzz.innings.BattingCard;
import com.krikbuzz.innings.BowlingCard;
import com.krikbuzz.innings.Innings;
import com.krikbuzz.innings.InningsService;
import com.krikbuzz.match.MatchService;
import com.krikbuzz.scoreboard.rules.InningsState;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScorecardService {

    private final MatchService matches;
    private final InningsService innings;

    ScorecardService(MatchService matches, InningsService innings) {
        this.matches = matches;
        this.innings = innings;
    }

    // One snapshot, so totals and player rows always agree even while balls are being written.
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ScorecardView current(String matchId) {
        var match = matches.require(matchId);
        var names = matches.playerNames();
        return new ScorecardView(matchId, match.cycle(), innings.ofGame(matchId, match.cycle()).stream()
                .map(i -> view(i, names))
                .toList());
    }

    /** One innings of any game still retained. */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ScorecardView.InningsView innings(String matchId, int cycle, int number) {
        var names = matches.playerNames();
        return innings.ofGame(matchId, cycle).stream()
                .filter(i -> i.number() == number)
                .map(i -> view(i, names))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No such innings"));
    }

    private ScorecardView.InningsView view(Innings i, Map<Long, String> names) {
        var batting = innings.battingCards(i.id());
        int extras = i.runs() - batting.stream().mapToInt(BattingCard::runs).sum();
        Double required = i.target() == null || i.completed() ? null
                : rate(i.target() - i.runs(), InningsState.MAX_BALLS - i.legalBalls());
        return new ScorecardView.InningsView(i.number(), i.battingTeamId(), i.runs(), i.wickets(),
                i.legalBalls(), overs(i.legalBalls()), extras, i.target(), rate(i.runs(), i.legalBalls()),
                required, i.completed(), i.strikerId(), i.nonStrikerId(), i.bowlerId(),
                batting.stream().map(c -> batter(c, names)).toList(),
                innings.bowlingCards(i.id()).stream().map(c -> bowler(c, names)).toList());
    }

    private static ScorecardView.Batter batter(BattingCard c, Map<Long, String> names) {
        double strikeRate = c.balls() == 0 ? 0 : round(100.0 * c.runs() / c.balls());
        return new ScorecardView.Batter(c.playerId(), names.get(c.playerId()), c.runs(), c.balls(), c.fours(),
                c.sixes(), strikeRate, c.dismissal() == null ? null : c.dismissal().name());
    }

    private static ScorecardView.Bowler bowler(BowlingCard c, Map<Long, String> names) {
        return new ScorecardView.Bowler(c.playerId(), names.get(c.playerId()), overs(c.legalBalls()),
                c.maidens(), c.runsConceded(), c.wickets(), rate(c.runsConceded(), c.legalBalls()));
    }

    /** Cricket notation: 4.3 means four overs and three balls. */
    private static String overs(int legalBalls) {
        return legalBalls / 6 + "." + legalBalls % 6;
    }

    /** Runs per six balls. */
    private static double rate(int runs, int balls) {
        return balls == 0 ? 0 : round(6.0 * runs / balls);
    }

    private static double round(double value) {
        return Math.round(value * 100) / 100.0;
    }
}
