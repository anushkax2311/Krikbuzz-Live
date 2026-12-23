package com.krikbuzz.chat;

import com.krikbuzz.common.ApiException;
import com.krikbuzz.common.LiveEvent;
import com.krikbuzz.common.RateLimiter;
import com.krikbuzz.match.MatchService;
import com.krikbuzz.moderation.ModerationService;
import com.krikbuzz.user.UserService;
import java.time.Duration;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Deliberately not @Transactional: no database connection is held while waiting for the AI. */
@Service
class ChatService {

    private final ChatRepository messages;
    private final MatchService matches;
    private final UserService users;
    private final ModerationService moderation;
    private final RateLimiter limiter;
    private final ApplicationEventPublisher events;

    ChatService(ChatRepository messages, MatchService matches, UserService users,
            ModerationService moderation, RateLimiter limiter, ApplicationEventPublisher events) {
        this.messages = messages;
        this.matches = matches;
        this.users = users;
        this.moderation = moderation;
        this.limiter = limiter;
        this.events = events;
    }

    ChatView post(long userId, String matchId, String text) {
        matches.require(matchId);
        // Counted before moderation, so blocked messages use up the allowance and AI quota is protected.
        limiter.require("chat:" + userId, 5, Duration.ofSeconds(10));
        String clean = text.strip();
        var verdict = moderation.check(clean);
        if (!verdict.allowed()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, verdict.reason());
        }
        var view = messages.save(new ChatMessage(matchId, userId, clean, verdict))
                .toView(users.get(userId).name());
        // save() has committed by now, so nothing unstored is ever broadcast.
        events.publishEvent(new LiveEvent(matchId, "chat", view));
        return view;
    }

    /** Oldest first. */
    List<ChatView> recent(String matchId) {
        matches.require(matchId);
        var latest = messages.findTop50ByMatchIdOrderByIdDesc(matchId);
        var names = users.names(latest.stream().map(ChatMessage::userId).distinct().toList());
        return latest.reversed().stream().map(m -> m.toView(names.get(m.userId()))).toList();
    }
}
