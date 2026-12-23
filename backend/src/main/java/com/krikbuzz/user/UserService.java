package com.krikbuzz.user;

import com.krikbuzz.common.ApiException;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    /** BCrypt only uses the first 72 bytes of a password. */
    public static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String dummyHash;

    UserService(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
        this.dummyHash = encoder.encode(UUID.randomUUID().toString());
    }

    public UserView create(String email, String rawPassword, String name, Role role) {
        var user = new User(normalize(email), encoder.encode(rawPassword), name.trim(), role);
        try {
            // No "does it exist?" check first: two requests could both pass it. The unique index decides.
            return users.saveAndFlush(user).toView();
        } catch (DataIntegrityViolationException e) {
            if (users.findByNormalizedEmail(normalize(email)).isPresent()) {
                throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
            }
            throw e;
        }
    }

    /** Empty for both "no such user" and "wrong password", so callers cannot tell them apart. */
    public Optional<UserView> authenticate(String email, String rawPassword) {
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            return Optional.empty();
        }
        var found = users.findByNormalizedEmail(normalize(email));
        // Always run BCrypt, even for unknown emails, so response time does not reveal who has an account.
        String hash = found.map(User::passwordHash).orElse(dummyHash);
        boolean matches = encoder.matches(rawPassword, hash);
        return matches ? found.map(User::toView) : Optional.empty();
    }

    public Optional<UserView> findByEmail(String email) {
        return users.findByNormalizedEmail(normalize(email)).map(User::toView);
    }

    /** Display names for a set of users, without exposing anything else about them. */
    public Map<Long, String> names(Collection<Long> ids) {
        return users.findAllById(ids).stream().map(User::toView)
                .collect(Collectors.toMap(UserView::id, UserView::name));
    }

    public UserView get(long id) {
        return require(id).toView();
    }

    @Transactional
    public UserView rename(long id, String name) {
        User user = require(id);
        user.rename(name.trim());
        return user.toView();
    }

    private User require(long id) {
        return users.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account no longer exists"));
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
