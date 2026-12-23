package com.krikbuzz.ai;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class GeminiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);

    private final String apiKey;
    private final String model;
    private final boolean enabled;
    private final ObjectMapper json;
    private final RestClient http;
    private final RestClient background;

    GeminiClient(@Value("${krikbuzz.ai.api-key}") String apiKey,
            @Value("${krikbuzz.ai.model}") String model,
            @Value("${krikbuzz.ai.enabled}") boolean enabled,
            @Value("${krikbuzz.ai.base-url}") String baseUrl,
            @Value("${krikbuzz.ai.timeout-ms}") long timeoutMs,
            ObjectMapper json) {
        this.apiKey = apiKey;
        this.model = model;
        this.enabled = enabled;
        this.json = json;
        this.http = client(baseUrl, Duration.ofMillis(timeoutMs));       // a user is waiting
        this.background = client(baseUrl, Duration.ofSeconds(10));      // nobody is waiting
    }

    private static RestClient client(String baseUrl, Duration timeout) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(timeout).build());
        factory.setReadTimeout(timeout);
        return RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    /**
     * @param instruction what the model must do (ours, trusted)
     * @param userContent data to work on (may be hostile)
     * @param schema      JSON Schema the answer must follow
     */
    public GeminiReply generate(String instruction, String userContent, Map<String, Object> schema) {
        return call(http, instruction, userContent, schema);
    }

    GeminiReply generateInBackground(String instruction, String userContent, Map<String, Object> schema) {
        return call(background, instruction, userContent, schema);
    }

    private GeminiReply call(RestClient client, String instruction, String userContent, Map<String, Object> schema) {
        if (!enabled || apiKey.isBlank()) {
            return new GeminiReply.Unavailable("AI is disabled");
        }
        var body = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", instruction))),
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", userContent)))),
                "generationConfig", Map.of("responseFormat",
                        Map.of("text", Map.of("mimeType", "APPLICATION_JSON", "schema", schema))));
        try {
            // The key goes in a header, never in the URL, so it cannot end up in access logs.
            String response = client.post()
                    .uri("/v1beta/models/{model}:generateContent", model)
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);
            return parse(json.readTree(response));
        } catch (RuntimeException e) {
            log.warn("Gemini call failed: {}", e.getClass().getSimpleName());
            return new GeminiReply.Unavailable(e.getClass().getSimpleName());
        }
    }

    private GeminiReply parse(JsonNode root) {
        JsonNode candidate = root.path("candidates").path(0);
        boolean blocked = root.path("promptFeedback").has("blockReason")
                || "SAFETY".equals(candidate.path("finishReason").asString(""))
                || "PROHIBITED_CONTENT".equals(candidate.path("finishReason").asString(""));
        if (blocked) {
            return new GeminiReply.Blocked();
        }
        var text = new StringBuilder();
        candidate.path("content").path("parts").forEach(part -> {
            if (!part.path("thought").asBoolean(false)) {
                text.append(part.path("text").asString(""));
            }
        });
        if (text.isEmpty()) {
            return new GeminiReply.Unavailable("Empty answer");
        }
        return new GeminiReply.Json(json.readTree(text.toString()));
    }
}
