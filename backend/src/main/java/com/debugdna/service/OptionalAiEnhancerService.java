package com.debugdna.service;

import com.debugdna.service.RuleBasedAnalyzerService.RuleAnalysisResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Optional AI mentor enhancement via environment-configured API key.
 * Falls back cleanly to rule-based analysis when no AI_API_KEY is configured.
 */
@Service
public class OptionalAiEnhancerService {

    private final String apiKey;
    private final String apiUrl;
    private final String model;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public OptionalAiEnhancerService(
            @Value("${app.ai.api-key:}") String apiKey,
            @Value("${app.ai.api-url:https://api.openai.com/v1/chat/completions}") String apiUrl,
            @Value("${app.ai.model:gpt-4o-mini}") String model,
            ObjectMapper objectMapper) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.apiUrl = apiUrl;
        this.model = model;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(6))
                .build();
    }

    public record EnhancementOutcome(String mode, String enhancedExplanation) {}

    public EnhancementOutcome tryEnhance(String sourceCode, RuleAnalysisResult baseline) {
        if (apiKey.isEmpty()) {
            return new EnhancementOutcome("RULE_BASED", baseline.solutionExplanation());
        }

        try {
            String prompt = "You are DebugDNA, a beginner-friendly Java mentor. Briefly explain why this Java code failed "
                    + "and how to think about fixing it in 3 short bullet points without giving away boilerplate:\n"
                    + "Detected summary: " + baseline.summary() + "\nCode:\n" + sourceCode;

            Map<String, Object> payload = Map.of(
                    "model", model,
                    "temperature", 0.3,
                    "max_tokens", 320,
                    "messages", List.of(
                            Map.of("role", "system", "content", "Explain Java bugs clearly to beginners."),
                            Map.of("role", "user", "content", prompt)
                    )
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl))
                    .timeout(Duration.ofSeconds(12))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                JsonNode root = objectMapper.readTree(response.body());
                String content = root.path("choices").path(0).path("message").path("content").asText("");
                if (!content.isBlank()) {
                    return new EnhancementOutcome("HYBRID_AI", content.trim());
                }
            }
        } catch (Exception ignored) {
            // Fall back seamlessly to rule-based engine
        }

        return new EnhancementOutcome("RULE_BASED", baseline.solutionExplanation());
    }
}
