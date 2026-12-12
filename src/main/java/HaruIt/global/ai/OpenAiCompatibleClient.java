package HaruIt.global.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Component
public class OpenAiCompatibleClient implements AiClient {
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);

    private final RestClient restClient;
    private final String model;
    private final boolean enabled;

    public OpenAiCompatibleClient(
            @Value("${haruit.ai.base-url:https://api.openai.com/v1}") String baseUrl,
            @Value("${haruit.ai.api-key:}") String apiKey,
            @Value("${haruit.ai.model:}") String model,
            @Value("${haruit.ai.timeout:10s}") Duration timeout) {
        this.model = model;
        this.enabled = !apiKey.isBlank() && !model.isBlank();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build());
        requestFactory.setReadTimeout(timeout);

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .build();

        if (!enabled)
            log.info("AI 설정(haruit.ai.api-key/model)이 비어 있어 AI 코멘트를 사용하지 않습니다.");
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public String model() {
        return model;
    }

    @Override
    public Optional<String> complete(String systemPrompt, String userPrompt) {
        if (!enabled)
            return Optional.empty();

        Map<String, Object> body = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)));
        try {
            ChatResponse response = restClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(ChatResponse.class);
            return Optional.ofNullable(response)
                    .map(ChatResponse::choices)
                    .filter(choices -> !choices.isEmpty())
                    .map(choices -> choices.getFirst().message())
                    .map(Message::content)
                    .filter(content -> !content.isBlank());
        } catch (RuntimeException e) {
            // 프롬프트·응답 본문은 남기지 않는다 (기록 데이터가 로그에 쌓이지 않게)
            log.warn("AI 호출 실패: {}", e.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ChatResponse(List<Choice> choices) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Choice(Message message) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Message(String content) {}
}
