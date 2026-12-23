package com.krikbuzz.chat;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matches/{id}/chat")
class ChatController {

    private final ChatService chat;

    ChatController(ChatService chat) {
        this.chat = chat;
    }

    record ChatRequest(@NotBlank @Size(max = 280) String text) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ChatView post(@AuthenticationPrincipal Jwt jwt, @PathVariable String id, @Valid @RequestBody ChatRequest body) {
        return chat.post(Long.parseLong(jwt.getSubject()), id, body.text());
    }

    @GetMapping
    List<ChatView> recent(@PathVariable String id) {
        return chat.recent(id);
    }
}
