package vn.rikkei.libra.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import vn.rikkei.libra.common.BusinessException;

/** Khách HTTP gọi API Chat Completions kiểu OpenAI bằng cấu hình từ môi trường. */
@Component
public class LlmClient {

    private static final Logger log = LoggerFactory.getLogger(LlmClient.class);
    private static final long MAX_RETRY_AFTER_MS = 3_000L;
    private static final long DEFAULT_RETRY_AFTER_MS = 1_000L;

    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final int timeoutSeconds;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public LlmClient(
            @Value("${llm.base-url}") String baseUrl,
            @Value("${llm.api-key:}") String apiKey,
            @Value("${llm.model}") String model,
            @Value("${llm.timeout-seconds:20}") int timeoutSeconds,
            ObjectMapper objectMapper) {
        this.baseUrl = normalizeBaseUrl(baseUrl);
        this.apiKey = apiKey == null ? "" : apiKey;
        this.model = model;
        this.timeoutSeconds = Math.max(1, timeoutSeconds);
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(this.timeoutSeconds))
                .build();
    }

    public String getModel() {
        return model;
    }

    /** Gửi system + user prompt tới LLM; tự động chờ và thử lại 1 lần nếu gặp HTTP 429. */
    public String chat(String systemPrompt, String userPrompt) {
        String requestJson = serializeRequest(systemPrompt, userPrompt);
        HttpResponse<String> response = sendRequest(requestJson);

        if (response.statusCode() == 429) {
            long waitMs = parseRetryAfterMillis(response);
            sleepQuietly(waitMs);
            response = sendRequest(requestJson);
        }

        if (response.statusCode() != 200) {
            log.warn("LLM trả về mã lỗi HTTP {} từ model {}", response.statusCode(), model);
            throw unavailableException();
        }

        return extractContent(response.body());
    }

    private HttpResponse<String> sendRequest(String requestJson) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/chat/completions"))
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestJson, StandardCharsets.UTF_8))
                    .build();
            return httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw unavailableException();
        } catch (IOException | IllegalArgumentException ex) {
            log.warn("Không gọi được dịch vụ LLM ({}): {}", model, ex.getClass().getSimpleName());
            throw unavailableException();
        }
    }

    private String serializeRequest(String systemPrompt, String userPrompt) {
        Map<String, Object> body = Map.of(
                "model", model,
                "temperature", 0.2,
                "response_format", Map.of("type", "json_object"),
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)));
        try {
            return objectMapper.writeValueAsString(body);
        } catch (JsonProcessingException ex) {
            throw unavailableException();
        }
    }

    private String extractContent(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            throw new InvalidModelOutputException("Phản hồi LLM rỗng");
        }
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode contentNode = root.path("choices").path(0).path("message").path("content");
            if (!contentNode.isTextual()) {
                throw new InvalidModelOutputException("Thiếu choices[0].message.content");
            }
            return contentNode.asText();
        } catch (JsonProcessingException ex) {
            throw new InvalidModelOutputException("Không đọc được JSON phản hồi từ LLM");
        }
    }

    private long parseRetryAfterMillis(HttpResponse<String> response) {
        String header = response.headers().firstValue("Retry-After").orElse("");
        if (header.isBlank()) {
            return DEFAULT_RETRY_AFTER_MS;
        }
        String trimmed = header.trim();
        try {
            long seconds = Long.parseLong(trimmed);
            if (seconds <= 0) {
                return 0L;
            }
            return Math.min(MAX_RETRY_AFTER_MS, seconds * 1_000L);
        } catch (NumberFormatException ignored) {
            try {
                ZonedDateTime target = ZonedDateTime.parse(trimmed, DateTimeFormatter.RFC_1123_DATE_TIME);
                long deltaMs = target.toInstant().toEpochMilli() - System.currentTimeMillis();
                return Math.max(0L, Math.min(MAX_RETRY_AFTER_MS, deltaMs));
            } catch (DateTimeParseException ex) {
                return DEFAULT_RETRY_AFTER_MS;
            }
        }
    }

    private void sleepQuietly(long millis) {
        if (millis <= 0) {
            return;
        }
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw unavailableException();
        }
    }

    private static String normalizeBaseUrl(String rawUrl) {
        String trimmed = rawUrl == null ? "" : rawUrl.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private static BusinessException unavailableException() {
        return new BusinessException(HttpStatus.SERVICE_UNAVAILABLE,
                "AI_UNAVAILABLE", "Dịch vụ AI tạm thời không phản hồi");
    }

    /** Ngoại lệ nội bộ báo đầu ra của mô hình sai định dạng để kích hoạt thử lại 1 lần. */
    static class InvalidModelOutputException extends RuntimeException {
        InvalidModelOutputException(String message) {
            super(message);
        }
    }
}
