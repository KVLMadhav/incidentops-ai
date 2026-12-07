package com.incidentops.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.incidentops.knowledge.EmbeddingClient;
import com.incidentops.knowledge.HashingEmbeddingClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.time.Duration;

@Configuration
public class AiConfig {
    /** Dimension must match vector(64) in db/postgres/V12__knowledge_pgvector.sql. */
    @Bean EmbeddingClient embeddingClient(@Value("${app.knowledge.embedding-dimension:64}") int dimension) {
        return new HashingEmbeddingClient(dimension);
    }

    @Bean AiModelClient aiModelClient(@Value("${app.ai.provider:none}") String provider,
                                      @Value("${app.ai.http.base-url:}") String baseUrl,
                                      @Value("${app.ai.http.api-key:}") String apiKey,
                                      @Value("${app.ai.http.model:}") String model,
                                      @Value("${app.ai.timeout-ms:20000}") long timeoutMs, ObjectMapper json) {
        return switch (provider.toLowerCase()) {
            case "fake" -> new FakeAiModelClient();
            case "http" -> new HttpAiModelClient(baseUrl, apiKey, model, Duration.ofMillis(timeoutMs), json);
            default -> new DisabledAiModelClient();
        };
    }
}
