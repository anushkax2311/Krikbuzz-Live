package com.krikbuzz.innings;

import com.krikbuzz.match.Match;
import com.krikbuzz.match.MatchService;
import com.krikbuzz.scoreboard.rules.CricketRules;
import com.krikbuzz.scoreboard.rules.Delivery;
import com.krikbuzz.scoreboard.rules.InningsState;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InningsService {

    private final InningsRepository innings;
    private final BattingCardRepository batting;
    private final BowlingCardRepository bowling;
    private final MatchService matches;

    InningsService(InningsRepository innings, BattingCardRepository batting,
            BowlingCardRepository bowling, MatchService matches) {
        this.innings = innings;
        this.batting = batting;
        this.bowling = bowling;
        this.matches = matches;
    }

    /** The innings the next ball belongs to, created on its first ball. Caller holds the match lock. */
    @Transactional(propagation = Propagation.MANDATORY)
    public Innings currentOrStart(Match match) {
        return innings.findByMatchIdAndCycleAndNumber(match.id(), match.cycle(), match.currentInnings())
                .orElseGet(() -> start(match));
    }

    private Innings start(Match match) {
        Integer target = match.currentInnings() == 1 ? null
                : innings.findByMatchIdAndCycleAndNumber(match.id(), match.cycle(), 1)
                        .orElseThrow(() -> new IllegalStateException("Second innings without a first"))
                        .runs() + 1;
        var state = InningsState.start(matches.battingOrder(match.battingTeamId()),
                matches.bowlers(match.bowlingTeamId()), target);
        return innings.save(new Innings(match.id(), match.cycle(), match.currentInnings(),
                match.battingTeamId(), match.bowlingTeamId(), state));
    }

    /** Rebuilds the rules state from the database, which is why a restart loses nothing. */
    public InningsState state(Innings i) {
        var bowled = bowling.findByInningsIdOrderById(i.id()).stream()
                .collect(Collectors.toMap(BowlingCard::playerId, BowlingCard::legalBalls));
        return new InningsState(matches.battingOrder(i.battingTeamId()), matches.bowlers(i.bowlingTeamId()),
                bowled, i.runs(), i.wickets(), i.legalBalls(), i.strikerId(), i.nonStrikerId(), i.bowlerId(),
                i.freeHit(), i.overConceded(), i.target());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(Innings i, InningsState before, Delivery d, CricketRules.Outcome outcome) {
        var striker = battingCard(i.id(), before.strikerId());
        striker.faced(d, outcome.dismissedId() != null);
        batting.save(striker);
        // Make sure the partner appears on the card even before facing a ball.
        batting.save(battingCard(i.id(), before.nonStrikerId()));

        var bowler = bowling.findByInningsIdAndPlayerId(i.id(), before.bowlerId())
                .orElseGet(() -> new BowlingCard(i.id(), before.bowlerId()));
        bowler.bowled(d, outcome.maiden());
        bowling.save(bowler);

        i.update(outcome.after());
    }

    private BattingCard battingCard(long inningsId, long playerId) {
        return batting.findByInningsIdAndPlayerId(inningsId, playerId)
                .orElseGet(() -> new BattingCard(inningsId, playerId));
    }

    public long id(String matchId, int cycle, int number) {
        return innings.findByMatchIdAndCycleAndNumber(matchId, cycle, number).orElseThrow().id();
    }

    public List<Innings> ofGame(String matchId, int cycle) {
        return innings.findByMatchIdAndCycleOrderByNumber(matchId, cycle);
    }

    public List<BattingCard> battingCards(long inningsId) {
        return batting.findByInningsIdOrderById(inningsId);
    }

    public List<BowlingCard> bowlingCards(long inningsId) {
        return bowling.findByInningsIdOrderById(inningsId);
    }

    @Transactional
    public int pruneCompletedBefore(Instant cutoff) {
        return innings.deleteCompletedBefore(cutoff);
    }
}
