package com.krikbuzz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.krikbuzz.simulator.MatchEngine;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestDatabase.class)
class AskApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired MatchEngine engine;

    @Test
    void answersFromDataAndRefusesTheRest() throws Exception {
        engine.simulate("demo", 12);
        var body = """
                {"email":"%s@example.com","password":"password","name":"Fan"}""".formatted(UUID.randomUUID());
        String token = json.readTree(mvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse().getContentAsString()).get("token").asString();

        assertThat(ask(token, "Who is the top scorer?")).startsWith("Top scorer in this match so far:");
        assertThat(ask(token, "Who won the last world cup?")).startsWith("I can't answer that");
    }

    private String ask(String token, String question) throws Exception {
        var response = mvc.perform(post("/api/matches/demo/ask").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"question\":\"" + question + "\"}"))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("answer").asString();
    }
}
