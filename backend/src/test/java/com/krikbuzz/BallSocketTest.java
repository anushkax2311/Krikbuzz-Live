package com.krikbuzz;

import static org.assertj.core.api.Assertions.assertThat;

import com.krikbuzz.simulator.MatchEngine;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestDatabase.class)
class BallSocketTest {

    @LocalServerPort int port;
    @Autowired MatchEngine engine;
    @Autowired ObjectMapper json;

    @Test
    void replayFlowsIntoLiveWithoutGapOrDuplicate() throws Exception {
        long since = engine.simulate("demo", 1).toSeq();
        engine.simulate("demo", 36);
        var received = new CopyOnWriteArrayList<Long>();
        var handler = new TextWebSocketHandler() {
            @Override
            protected void handleTextMessage(WebSocketSession session, TextMessage message) {
                var frame = json.readTree(message.getPayload());
                assertThat(frame.get("type").asString()).isEqualTo("ball");
                received.add(frame.get("seq").asLong());
            }
        };
        var session = new StandardWebSocketClient()
                .execute(handler, "ws://localhost:" + port + "/ws?matchId=demo&since=" + since)
                .get();
        for (int i = 0; i < 20; i++) {
            engine.simulate("demo", 3);
        }
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (received.size() < 96 && System.nanoTime() < deadline) {
            Thread.sleep(20);
        }
        session.close();
        List<Long> expected = LongStream.rangeClosed(since + 1, since + 96).boxed().toList();
        assertThat(received).containsExactlyElementsOf(expected);
    }
}
