package com.krikbuzz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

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

/** AI is disabled in tests, so this also proves chat works on the local rules alone. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestDatabase.class)
class ChatApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void sixthMessageInTenSecondsIsLimited() throws Exception {
        String token = fan();
        for (int i = 0; i < 5; i++) {
            assertThat(say(token, "Great shot " + i)).isEqualTo(201);
        }
        assertThat(say(token, "One more")).isEqualTo(429);
    }

    @Test
    void abuseIsRejectedAndNeverStored() throws Exception {
        String marker = UUID.randomUUID().toString().replaceAll("[0-9-]", "x");
        assertThat(say(fan(), "idiot " + marker)).isEqualTo(422);
        String history = mvc.perform(get("/api/matches/demo/chat")).andReturn().getResponse().getContentAsString();
        assertThat(history).doesNotContain(marker);
    }

    @Test
    void anonymousAndBlankAreRejected() throws Exception {
        assertThat(say("bad-token", "hello")).isEqualTo(401);
        assertThat(say(fan(), "   ")).isEqualTo(400);
    }

    private int say(String token, String text) throws Exception {
        return mvc.perform(post("/api/matches/demo/chat").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"" + text + "\"}"))
                .andReturn().getResponse().getStatus();
    }

    private String fan() throws Exception {
        var body = """
                {"email":"%s@example.com","password":"password","name":"Fan"}""".formatted(UUID.randomUUID());
        var response = mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("token").asString();
    }
}
