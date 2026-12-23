package com.krikbuzz.auth;

import com.krikbuzz.common.ApiException;
import com.krikbuzz.security.JwtService;
import com.krikbuzz.user.Role;
import com.krikbuzz.user.UserService;
import com.krikbuzz.user.UserView;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
class AuthService {

    private final UserService users;
    private final JwtService jwt;

    AuthService(UserService users, JwtService jwt) {
        this.users = users;
        this.jwt = jwt;
    }

    AuthResponse signup(SignupRequest request) {
        return respond(users.create(request.email(), request.password(), request.name(), Role.FAN));
    }

    AuthResponse login(LoginRequest request) {
        return users.authenticate(request.email(), request.password())
                .map(this::respond)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
    }

    private AuthResponse respond(UserView user) {
        return new AuthResponse(jwt.issue(user.id(), user.role().name()), user);
    }
}
