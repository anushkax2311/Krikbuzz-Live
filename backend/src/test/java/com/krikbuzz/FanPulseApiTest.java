package com.krikbuzz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestDatabase.class)
class FanPulseApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void reactionsNeedLoginAndAValidType() throws Exception {
        mvc.perform(post("/api/matches/demo/reactions").contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"FIRE\"}"))
                .andExpect(status().isUnauthorized());
        String token = fan();
        assertThat(react(token, "{\"type\":\"PARTY\"}")).isEqualTo(400);
        assertThat(react(token, "{}")).isEqualTo(400);
        assertThat(react(token, "{\"type\":\"FIRE\"}")).isEqualTo(201);
    }

    @Test
    void unknownMatchIs404() throws Exception {
        mvc.perform(post("/api/matches/nope/reactions").header("Authorization", "Bearer " + fan())
                .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"FIRE\"}")).andExpect(status().isNotFound());
        mvc.perform(get("/api/matches/nope/pulse")).andExpect(status().isNotFound());
    }

    @Test
    void pulseIsPublicAndCountsExactlyWhatFansDid() throws Exception {
        JsonNode before = pulse();
        String token = fan();
        react(token, "{\"type\":\"FIRE\"}");
        react(token, "{\"type\":\"FIRE\"}");
        react(token, "{\"type\":\"SAD\"}");
        JsonNode after = pulse();

        assertThat(after.get("windowMinutes").asInt()).isEqualTo(10);
        assertThat(after.get("perMinute")).hasSize(10);
        assertThat(after.get("totalReactions").asLong() - before.get("totalReactions").asLong()).isEqualTo(3);
        assertThat(after.get("reactions").get("FIRE").asLong() - before.get("reactions").get("FIRE").asLong()).isEqualTo(2);
        assertThat(after.get("reactions").get("SAD").asLong() - before.get("reactions").get("SAD").asLong()).isEqualTo(1);
        assertThat(after.get("sentiment").get("positive").asLong() - before.get("sentiment").get("positive").asLong()).isEqualTo(2);
        assertThat(after.get("sentiment").get("negative").asLong() - before.get("sentiment").get("negative").asLong()).isEqualTo(1);
    }

    @Test
    void thirtyFirstReactionInAMinuteIsRateLimited() throws Exception {
        String token = fan();
        for (int i = 0; i < 30; i++) {
            assertThat(react(token, "{\"type\":\"CLAP\"}")).isEqualTo(201);
        }
        mvc.perform(post("/api/matches/demo/reactions").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"CLAP\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().exists("Retry-After"));
    }

    private int react(String token, String body) throws Exception {
        return mvc.perform(post("/api/matches/demo/reactions").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andReturn().getResponse().getStatus();
    }

    private JsonNode pulse() throws Exception {
        return json.readTree(mvc.perform(get("/api/matches/demo/pulse")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }

    private String fan() throws Exception {
        var body = """
                {"email":"%s@example.com","password":"password","name":"Fan"}""".formatted(UUID.randomUUID());
        var response = mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("token").asString();
    }
}
