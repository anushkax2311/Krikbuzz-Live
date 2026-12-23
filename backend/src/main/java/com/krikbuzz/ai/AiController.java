package com.krikbuzz.ai;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matches/{id}")
class AiController {

    private final AskService ask;
    private final CommentaryService commentary;
    private final SummaryService summaries;

    AiController(AskService ask, CommentaryService commentary, SummaryService summaries) {
        this.ask = ask;
        this.commentary = commentary;
        this.summaries = summaries;
    }

    record AskRequest(@NotBlank @Size(max = 300) String question) {
    }

    record AskResponse(String answer) {
    }

    @PostMapping("/ask")
    AskResponse ask(@AuthenticationPrincipal Jwt jwt, @PathVariable String id, @Valid @RequestBody AskRequest body) {
        return new AskResponse(ask.ask(Long.parseLong(jwt.getSubject()), id, body.question()));
    }

    @GetMapping("/commentary")
    List<CommentaryService.Line> commentary(@PathVariable String id,
            @RequestParam(defaultValue = "50") @Min(1) @Max(200) int limit) {
        return commentary.latest(id, limit);
    }

    @GetMapping("/summaries")
    List<SummaryService.View> summaries(@PathVariable String id) {
        return summaries.recent(id);
    }
}
