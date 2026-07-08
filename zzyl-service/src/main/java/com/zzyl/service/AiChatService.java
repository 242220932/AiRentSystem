package com.zzyl.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

@Service
public class AiChatService {

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    @Value("${groq.model}")
    private String model;

    public AiChatService(
            WebClient.Builder webClientBuilder,
            ObjectMapper objectMapper,
            @Value("${groq.base-url}") String baseUrl,
            @Value("${groq.api-key}") String apiKey) {

        this.objectMapper = objectMapper;
        this.webClient = webClientBuilder
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .defaultHeader(HttpHeaders.USER_AGENT, "curl/8.0")
                .build();
    }

    public Flux<String> streamChat(String prompt) {
        if (prompt == null || prompt.trim().isEmpty()) {
            return Flux.just("请输入你的问题。");
        }

        Map<String, Object> requestBody = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content", "You are a helpful assistant."),
                        Map.of("role", "user", "content", prompt.trim())
                ),
                "stream", true
        );

        return webClient.post()
                .uri("/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_EVENT_STREAM)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToFlux(String.class)
                .map(line -> line == null ? "" : line.trim())
                .filter(line -> !line.isEmpty())
                .filter(line -> !"[DONE]".equals(line) && !"data: [DONE]".equals(line))
                .map(line -> line.startsWith("data:") ? line.substring(5).trim() : line)
                .filter(line -> !line.isEmpty() && !"[DONE]".equals(line))
                .map(this::extractContent)
                .filter(text -> !text.isEmpty())
                .onErrorResume(e -> Flux.just("AI 服务暂时不可用，请稍后再试。"));
    }

    private String extractContent(String json) {
        try {
            JsonNode root = objectMapper.readTree(json);
            JsonNode choices = root.path("choices");
            if (!choices.isArray() || choices.isEmpty()) {
                return "";
            }
            JsonNode contentNode = choices.get(0).path("delta").path("content");
            return contentNode.isMissingNode() || contentNode.isNull() ? "" : contentNode.asText();
        } catch (Exception e) {
            return "";
        }
    }
}
