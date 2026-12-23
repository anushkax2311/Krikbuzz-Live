package com.krikbuzz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.krikbuzz.prediction.Bucket;
import com.krikbuzz.simulator.MatchEngine;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestDatabase.class)
class PredictionApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired MatchEngine engine;

    @Test
    void concurrentDuplicatesCreateOnePrediction() throws Exception {
        freshGame();
        String token = fan();
        try (var pool = Executors.newFixedThreadPool(8)) {
            List<CompletableFuture<Integer>> calls = IntStream.range(0, 8)
                    .mapToObj(i -> CompletableFuture.<Integer>supplyAsync(() -> predict(token, 2, 3, "6-10"), pool))
                    .toList();
            assertThat(calls.stream().map(CompletableFuture::join).toList())
                    .containsOnlyOnce(201).filteredOn(s -> s == 409).hasSize(7);
        }
    }

    @Test
    void startedOverIsLockedAndBadInputRejected() {
        freshGame();
        String token = fan();
        assertThat(predict(token, 1, 1, "6-10")).isEqualTo(409);
        assertThat(predict(token, 1, 2, "7-9")).isEqualTo(400);
        assertThat(predict(token, 3, 2, "0-5")).isEqualTo(400);
        assertThat(predict("not-a-token", 1, 2, "0-5")).isEqualTo(401);
    }

    @Test
    void predictionIsScoredWhenTheOverEnds() throws Exception {
        freshGame();
        String token = fan();
        assertThat(predict(token, 1, 2, "6-10")).isEqualTo(201);
        engine.simulate("demo", 36);

        int cycle = fetch("/api/matches", token).get(0).get("cycle").asInt();
        int runs = 0;
        for (JsonNode ball : fetch("/api/matches/demo/balls", token).get("balls")) {
            JsonNode data = ball.get("data");
            if (data.get("cycle").asInt() == cycle && data.get("innings").asInt() == 1
                    && data.get("over").asInt() == 2) {
                runs += data.get("runs").get("total").asInt();
            }
        }
        JsonNode mine = fetch("/api/matches/demo/predictions", token).get(0);
        assertThat(mine.get("status").asString()).isEqualTo("SCORED");
        assertThat(mine.get("points").asInt()).isEqualTo(Bucket.MEDIUM.points(runs));
        assertThat(fetch("/api/matches/demo/leaderboard", token).isEmpty()).isFalse();
    }

    /** Bowls until a new game has just begun, so over 2 has not started. */
    private void freshGame() {
        try {
            int start = fetch("/api/matches", null).get(0).get("cycle").asInt();
            while (fetch("/api/matches", null).get(0).get("cycle").asInt() == start) {
                engine.simulate("demo", 1);
            }
            engine.simulate("demo", 1);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private String fan() {
        try {
            var body = """
                    {"email":"%s@example.com","password":"password","name":"Fan"}""".formatted(UUID.randomUUID());
            var response = mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andReturn().getResponse().getContentAsString();
            return json.readTree(response).get("token").asString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private int predict(String token, int innings, int over, String bucket) {
        try {
            var body = """
                    {"innings":%d,"over":%d,"bucket":"%s"}""".formatted(innings, over, bucket);
            return mvc.perform(post("/api/matches/demo/predictions")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andReturn().getResponse().getStatus();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private JsonNode fetch(String path, String token) throws Exception {
        var request = get(path);
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return json.readTree(mvc.perform(request).andReturn().getResponse().getContentAsString());
    }
}
