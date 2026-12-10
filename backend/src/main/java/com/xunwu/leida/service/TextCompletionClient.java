package com.xunwu.leida.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
public class TextCompletionClient {
    private final ObjectMapper mapper;
    private final RestClient client;
    private final String apiKey;
    private final String model;

    public TextCompletionClient(ObjectMapper mapper,
                                @Value("${app.image-match.base-url}") String baseUrl,
                                @Value("${app.image-match.api-key:}") String apiKey,
                                @Value("${app.image-match.model}") String model) {
        this.mapper = mapper;
        this.apiKey = apiKey.strip();
        this.model = model;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3_000);
        factory.setReadTimeout(20_000);
        this.client = RestClient.builder().baseUrl(baseUrl.replaceAll("/+$", "")).requestFactory(factory).build();
    }

    boolean isConfigured() {
        return !apiKey.isBlank();
    }

    JsonNode complete(String instructions, Map<String, ?> input, int maxTokens) throws JsonProcessingException {
        JsonNode response = client.post().uri("/chat/completions")
                .headers(headers -> headers.setBearerAuth(apiKey))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("model", model, "temperature", 0.1, "max_tokens", maxTokens,
                        "messages", List.of(Map.of("role", "system", "content", instructions),
                                Map.of("role", "user", "content", mapper.writeValueAsString(input)))))
                .retrieve().body(JsonNode.class);
        if (response == null) throw new IllegalArgumentException("Empty model response");
        String content = response.path("choices").path(0).path("message").path("content").asText().strip();
        JsonNode result = mapper.readTree(content.replaceFirst("(?i)^```(?:json)?\\s*", "").replaceFirst("\\s*```$", ""));
        if (result == null || !result.isObject()) throw new IllegalArgumentException("Invalid model response");
        return result;
    }
}
