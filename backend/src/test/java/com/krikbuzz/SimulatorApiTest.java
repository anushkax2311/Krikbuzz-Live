package com.krikbuzz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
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
class SimulatorApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void sequenceStaysContiguousWhenSimulationsRace() throws Exception {
        String admin = adminToken();
        long before = simulate(admin, 1);
        try (var pool = Executors.newFixedThreadPool(5)) {
            IntStream.range(0, 10)
                    .mapToObj(i -> CompletableFuture.runAsync(() -> {
                        try {
                            simulate(admin, 30);
                        } catch (Exception e) {
                            throw new IllegalStateException(e);
                        }
                    }, pool))
                    .toList()
                    .forEach(CompletableFuture::join);
        }
        JsonNode balls = fetch("/api/matches/demo/balls?since=" + before).get("balls");
        List<Long> seqs = IntStream.range(0, balls.size()).mapToObj(i -> balls.get(i).get("seq").asLong()).toList();
        assertThat(seqs).containsExactlyElementsOf(LongStream.rangeClosed(before + 1, before + 300).boxed().toList());
        assertThat(balls.get(0).get("type").asString()).isEqualTo("ball");
    }

    @Test
    void scorecardAgreesWithItself() throws Exception {
        simulate(adminToken(), 36);
        for (JsonNode innings : fetch("/api/matches/demo/scorecard").get("innings")) {
            int batterRuns = 0;
            for (JsonNode batter : innings.get("batting")) {
                batterRuns += batter.get("runs").asInt();
            }
            assertThat(batterRuns + innings.get("extras").asInt()).isEqualTo(innings.get("runs").asInt());
        }
    }

    @Test
    void publicReadsAndBadInput() throws Exception {
        mvc.perform(get("/api/matches")).andExpect(status().isOk());
        mvc.perform(get("/api/matches/demo/balls?since=-1")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/matches/nope/balls")).andExpect(status().isNotFound());
        mvc.perform(post("/api/matches/demo/simulate").header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"balls\":1000}"))
                .andExpect(status().isBadRequest());
    }

    private String adminToken() throws Exception {
        var response = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@test.local\",\"password\":\"test-only-admin-password\"}"))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("token").asString();
    }

    /** Returns the last sequence number written. */
    private long simulate(String token, int balls) throws Exception {
        var response = mvc.perform(post("/api/matches/demo/simulate").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"balls\":" + balls + "}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("toSeq").asLong();
    }

    private JsonNode fetch(String path) throws Exception {
        return json.readTree(mvc.perform(get(path)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }
}
