package com.krikbuzz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestDatabase.class)
class AuthApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtEncoder encoder;

    @Test
    void healthIsPublicAndExact() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"status\":\"ok\"}", org.springframework.test.json.JsonCompareMode.STRICT));
    }

    @Test
    void signupReturnsTokenAndUserWithoutSecrets() throws Exception {
        String email = email();
        // The exact request from the brief: "password" is 8 characters and must be accepted.
        signup(email, "password", "Cricket Fan")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value(email))
                .andExpect(jsonPath("$.user.role").value("FAN"))
                .andExpect(jsonPath("$.user.password").doesNotExist())
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
        String hash = jdbc.queryForObject("select password_hash from users where email = ?", String.class, email);
        assertThat(hash).startsWith("$2a$12$").doesNotContain("password");
    }

    @Test
    void signupIgnoresRequestedRole() throws Exception {
        post("/api/auth/signup", """
                {"email":"%s","password":"password","name":"Sneaky","role":"ADMIN"}""".formatted(email()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("FAN"));
    }

    @Test
    void duplicateEmailIsRejectedRegardlessOfCase() throws Exception {
        String email = email();
        signup(email, "password", "One").andExpect(status().isCreated());
        signup(email.toUpperCase(), "password", "Two").andExpect(status().isConflict());
    }

    @Test
    void concurrentSignupsCreateExactlyOneAccount() throws Exception {
        String email = email();
        try (var pool = Executors.newFixedThreadPool(8)) {
            List<CompletableFuture<Integer>> calls = IntStream.range(0, 8)
                    .mapToObj(i -> CompletableFuture.supplyAsync(() -> {
                        try {
                            return signup(email, "password", "Racer").andReturn().getResponse().getStatus();
                        } catch (Exception e) {
                            throw new IllegalStateException(e);
                        }
                    }, pool))
                    .toList();
            List<Integer> statuses = calls.stream().map(CompletableFuture::join).toList();
            assertThat(statuses).containsOnlyOnce(201).filteredOn(s -> s == 409).hasSize(7);
        }
    }

    @Test
    void invalidSignupListsFieldErrors() throws Exception {
        signup("not-an-email", "short", " ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists())
                .andExpect(jsonPath("$.errors.name").exists());
        signup(email(), "é".repeat(37), "Long").andExpect(status().isBadRequest());
        post("/api/auth/signup", "{broken").andExpect(status().isBadRequest());
    }

    @Test
    void loginSucceedsAndFailuresAreIndistinguishable() throws Exception {
        String email = email();
        signup(email, "password", "Fan").andExpect(status().isCreated());
        login(email, "password").andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty());
        String wrongPassword = body(login(email, "wrong-password").andExpect(status().isUnauthorized()));
        String unknownUser = body(login(email(), "password").andExpect(status().isUnauthorized()));
        assertThat(wrongPassword).isEqualTo(unknownUser);
    }

    @Test
    void tokenGivesAccessToOwnProfileOnly() throws Exception {
        String email = email();
        String token = token(signup(email, "password", "Before"));
        mvc.perform(get("/api/users/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));
        mvc.perform(patch("/api/users/me").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"After\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("After"));
    }

    @Test
    void missingTamperedExpiredAndForeignTokensAreRejected() throws Exception {
        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
        String token = token(signup(email(), "password", "Fan"));
        String[] parts = token.split("\\.");
        String forged = parts[0] + "." + parts[1] + "." + "A".repeat(parts[2].length());
        me(forged).andExpect(status().isUnauthorized());
        Instant now = Instant.now();
        me(sign("krikbuzz", now.minusSeconds(7200), now.minusSeconds(3600))).andExpect(status().isUnauthorized());
        me(sign("someone-else", now, now.plusSeconds(600))).andExpect(status().isUnauthorized());
    }

    @Test
    void simulateRequiresAdmin() throws Exception {
        var path = "/api/matches/demo/simulate";
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(path))
                .andExpect(status().isUnauthorized());
        String fan = token(signup(email(), "password", "Fan"));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(path)
                        .header("Authorization", "Bearer " + fan))
                .andExpect(status().isForbidden());
        // The admin passes authorization.
        String admin = token(login("admin@test.local", "test-only-admin-password"));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(path)
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk());
    }

    private static String email() {
        return "fan-" + UUID.randomUUID() + "@example.com";
    }

    private ResultActions post(String path, String body) throws Exception {
        return mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(path)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions signup(String email, String password, String name) throws Exception {
        return post("/api/auth/signup", """
                {"email":"%s","password":"%s","name":"%s"}""".formatted(email, password, name));
    }

    private ResultActions login(String email, String password) throws Exception {
        return post("/api/auth/login", """
                {"email":"%s","password":"%s"}""".formatted(email, password));
    }

    private ResultActions me(String token) throws Exception {
        return mvc.perform(get("/api/users/me").header("Authorization", "Bearer " + token));
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }

    private String token(ResultActions result) throws Exception {
        return json.readTree(body(result)).get("token").asString();
    }

    private String sign(String issuer, Instant issuedAt, Instant expiresAt) {
        var claims = JwtClaimsSet.builder().issuer(issuer).subject("1").claim("role", "ADMIN")
                .issuedAt(issuedAt).expiresAt(expiresAt).build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
