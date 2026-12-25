package com.krikbuzz.auth;

import com.krikbuzz.common.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
class AuthController {

    private final AuthService auth;

    private final RateLimiter limiter;
    private final int signupPerMinute;
    private final int loginPerMinute;

    AuthController(AuthService auth, RateLimiter limiter,
            @Value("${krikbuzz.limits.signup-per-minute:100}") int signupPerMinute,
            @Value("${krikbuzz.limits.login-per-minute:10}") int loginPerMinute) {
        this.auth = auth;
        this.limiter = limiter;
        this.signupPerMinute = signupPerMinute;
        this.loginPerMinute = loginPerMinute;
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    AuthResponse signup(@Valid @RequestBody SignupRequest request, HttpServletRequest http) {
        // Per address, and generous: a whole classroom can share one.
        limiter.require("signup:" + http.getRemoteAddr(), signupPerMinute, Duration.ofMinutes(1));
        return auth.signup(request);
    }

    @PostMapping("/login")
    AuthResponse login(@Valid @RequestBody LoginRequest request) {
        // Per account, so guessing one password is slow from any number of addresses.
        limiter.require("login:" + request.email().trim().toLowerCase(Locale.ROOT), loginPerMinute,
                Duration.ofMinutes(1));
        return auth.login(request);
    }
}
