package com.krikbuzz.fanpulse;

import com.krikbuzz.chat.ChatStats;
import com.krikbuzz.common.LiveEvent;
import com.krikbuzz.common.RateLimiter;
import com.krikbuzz.match.MatchService;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Service
class FanPulseService {

    static final int WINDOW_MINUTES = 10;

    private final ReactionRepository reactions;
    private final ChatStats chat;
    private final MatchService matches;
    private final RateLimiter limiter;
    private final ApplicationEventPublisher events;

    FanPulseService(ReactionRepository reactions, ChatStats chat, MatchService matches, RateLimiter limiter,
            ApplicationEventPublisher events) {
        this.reactions = reactions;
        this.chat = chat;
        this.matches = matches;
        this.limiter = limiter;
        this.events = events;
    }

    void react(long userId, String matchId, ReactionType type) {
        matches.require(matchId);
        limiter.require("react:" + userId, 30, Duration.ofMinutes(1));
        reactions.save(new Reaction(matchId, userId, type));
        events.publishEvent(new LiveEvent(matchId, "reaction", Map.of("type", type.name())));
    }

    PulseCalculator.Pulse pulse(String matchId) {
        matches.require(matchId);
        Instant now = Instant.now();
        Instant since = now.minus(Duration.ofMinutes(WINDOW_MINUTES));
        var recent = reactions.since(matchId, since);
        return PulseCalculator.compute(recent.stream().map(Reaction::type).toList(),
                recent.stream().map(Reaction::createdAt).toList(), chat.sentimentSince(matchId, since), now, WINDOW_MINUTES);
    }
}
