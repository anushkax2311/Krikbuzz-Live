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
class WhatIfApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void winProbabilityIsPublicAndLabelledAnEstimate() throws Exception {
        startMatch();
        JsonNode w = json.readTree(mvc.perform(get("/api/matches/demo/win-probability")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        assertThat(w.get("label").asString()).containsIgnoringCase("estimate");
        assertThat(w.get("battingWinPct").asDouble() + w.get("bowlingWinPct").asDouble()).isBetween(99.9, 100.1);
    }

    @Test
    void whatIfNeedsLogin() throws Exception {
        mvc.perform(post("/api/matches/demo/what-if").contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"WICKETS\",\"wickets\":1}")).andExpect(status().isUnauthorized());
    }

    @Test
    void runsScenarioIsHypotheticalAndAddsTheRuns() throws Exception {
        startMatch();
        JsonNode r = whatIf(fan(), "{\"type\":\"RUNS\",\"overs\":1,\"runs\":15}", 200);
        assertThat(r.get("hypothetical").asBoolean()).isTrue();
        assertThat(r.get("disclaimer").asString()).isNotBlank();
        assertThat(r.get("ifThisHappens").get("runs").asInt()).isEqualTo(r.get("actual").get("runs").asInt() + 15);
    }

    @Test
    void wicketsScenarioNeverLosesMoreThanTen() throws Exception {
        startMatch();
        JsonNode r = whatIf(fan(), "{\"type\":\"WICKETS\",\"wickets\":10}", 200);
        assertThat(r.get("ifThisHappens").get("wickets").asInt()).isEqualTo(10);
        assertThat(r.get("ifThisHappens").get("wickets").asInt()).isGreaterThanOrEqualTo(r.get("actual").get("wickets").asInt());
    }

    @Test
    void badScenariosAreRejected() throws Exception {
        startMatch();
        String token = fan();
        whatIf(token, "{\"type\":\"NOPE\"}", 400);
        whatIf(token, "{\"type\":\"RUNS\",\"overs\":99,\"runs\":5}", 400);
        whatIf(token, "{\"type\":\"RUNS\",\"overs\":1}", 400);
        whatIf(token, "{\"type\":\"WICKETS\",\"wickets\":0}", 400);
    }

    private JsonNode whatIf(String token, String body, int expected) throws Exception {
        var result = mvc.perform(post("/api/matches/demo/what-if").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().is(expected)).andReturn();
        return json.readTree(result.getResponse().getContentAsString());
    }

    /** The model needs at least one ball on the board. */
    private void startMatch() throws Exception {
        var login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@test.local\",\"password\":\"test-only-admin-password\"}"))
                .andReturn().getResponse().getContentAsString();
        mvc.perform(post("/api/matches/demo/simulate").header("Authorization", "Bearer " + json.readTree(login).get("token").asString())
                .contentType(MediaType.APPLICATION_JSON).content("{\"balls\":8}")).andExpect(status().isOk());
    }

    private String fan() throws Exception {
        var body = """
                {"email":"%s@example.com","password":"password","name":"Fan"}""".formatted(UUID.randomUUID());
        var response = mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("token").asString();
    }
}
