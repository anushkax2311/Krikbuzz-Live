package com.krikbuzz.user;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/me")
class UserController {

    private final UserService users;

    UserController(UserService users) {
        this.users = users;
    }

    record UpdateProfileRequest(@NotBlank @Size(max = 60) String name) {
    }

    // The id always comes from the verified token, never from the URL or body.
    @GetMapping
    UserView me(@AuthenticationPrincipal Jwt jwt) {
        return users.get(Long.parseLong(jwt.getSubject()));
    }

    @PatchMapping
    UserView update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateProfileRequest body) {
        return users.rename(Long.parseLong(jwt.getSubject()), body.name());
    }
}
