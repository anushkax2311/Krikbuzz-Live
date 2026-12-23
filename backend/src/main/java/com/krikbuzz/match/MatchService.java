package com.krikbuzz.match;

import com.krikbuzz.common.ApiException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MatchService {

    private final MatchRepository matches;
    private final TeamRepository teams;
    private final PlayerRepository players;

    MatchService(MatchRepository matches, TeamRepository teams, PlayerRepository players) {
        this.matches = matches;
        this.teams = teams;
        this.players = players;
    }

    public List<MatchSummary> list() {
        Map<Long, TeamView> byId = teams.findAll().stream()
                .map(Team::toView)
                .collect(Collectors.toMap(TeamView::id, Function.identity()));
        return matches.findAll().stream()
                .map(m -> new MatchSummary(m.id(), byId.get(m.homeTeamId()), byId.get(m.awayTeamId()),
                        m.status(), m.cycle(), m.currentInnings()))
                .toList();
    }

    public Match require(String id) {
        return matches.findById(id).orElseThrow(MatchService::notFound);
    }

    public List<String> ids() {
        return matches.findAll().stream().map(Match::id).toList();
    }

    /** MANDATORY: a row lock is meaningless outside the caller's transaction. */
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Match> claimDue(String id, Instant now) {
        return matches.claimDue(id, now);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Match lock(String id) {
        return matches.lockById(id).orElseThrow(MatchService::notFound);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Match lockShared(String id) {
        return matches.lockSharedById(id).orElseThrow(MatchService::notFound);
    }

    public List<Long> battingOrder(long teamId) {
        return players.findByTeamIdOrderByBattingOrder(teamId).stream().map(Player::id).toList();
    }

    public List<Long> bowlers(long teamId) {
        return players.findByTeamIdOrderByBattingOrder(teamId).stream()
                .filter(Player::bowls).map(Player::id).toList();
    }

    public Map<Long, String> playerNames() {
        return players.findAll().stream().collect(Collectors.toMap(Player::id, Player::name));
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "Match not found");
    }
}
