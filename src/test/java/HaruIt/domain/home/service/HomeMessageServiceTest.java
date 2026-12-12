package HaruIt.domain.home.service;

import HaruIt.domain.home.dto.HomeMessageResponse;
import HaruIt.global.ai.AiClient;
import HaruIt.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.time.LocalDate;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
class HomeMessageServiceTest {
    @Autowired private HomeMessageService homeMessageService;
    @Autowired private FakeAiClient aiClient;

    private LocalDate date;

    @BeforeEach
    void setUp() {
        aiClient.reset();
        // 테스트끼리 같은 날짜를 쓰지 않도록 임의의 과거 날짜 사용
        date = LocalDate.of(2000, 1, 1).plusDays(ThreadLocalRandom.current().nextInt(0, 9000));
    }

    @Test
    void 저장된_문구가_없으면_기본_문구() {
        HomeMessageResponse response = homeMessageService.getFor(date);

        assertThat(response.aiGenerated()).isFalse();
        assertThat(response.message()).isEqualTo(CheerMessages.fallback(date));
    }

    @Test
    void AI_문구를_한_번만_생성하고_저장된_문구를_쓴다() {
        assertThat(homeMessageService.generateIfAbsent(date)).isTrue();
        assertThat(homeMessageService.generateIfAbsent(date)).isFalse();

        HomeMessageResponse response = homeMessageService.getFor(date);
        assertThat(response.aiGenerated()).isTrue();
        assertThat(response.message()).isEqualTo("오늘도 천천히 힘내요.");
        assertThat(aiClient.calls()).isEqualTo(1);
    }

    @Test
    void AI_호출이_실패하면_저장하지_않고_기본_문구() {
        aiClient.respond(Optional::empty);

        assertThat(homeMessageService.generateIfAbsent(date)).isFalse();
        assertThat(homeMessageService.getFor(date).aiGenerated()).isFalse();
    }

    @Test
    void 금칙어가_섞인_문구는_저장하지_않는다() {
        aiClient.respond(() -> Optional.of("다이어트도 화이팅이에요."));

        assertThat(homeMessageService.generateIfAbsent(date)).isFalse();
        assertThat(homeMessageService.getFor(date).aiGenerated()).isFalse();
    }

    @Test
    void AI가_꺼져_있으면_호출하지_않는다() {
        aiClient.disable();

        assertThat(homeMessageService.generateIfAbsent(date)).isFalse();
        assertThat(aiClient.calls()).isZero();
    }

    // @SpringBootTest가 중첩 @TestConfiguration을 자동으로 읽는다. @Primary라 실제 AI 클라이언트 대신 주입됨
    @TestConfiguration(proxyBeanMethods = false)
    static class FakeAiConfig {
        @Bean
        @Primary
        FakeAiClient fakeAiClient() {
            return new FakeAiClient();
        }
    }

    static class FakeAiClient implements AiClient {
        private final AtomicInteger calls = new AtomicInteger();
        private volatile boolean enabled;
        private volatile Supplier<Optional<String>> response;

        void reset() {
            calls.set(0);
            enabled = true;
            response = () -> Optional.of("\"오늘도 천천히 힘내요.\"");
        }

        void respond(Supplier<Optional<String>> response) {
            this.response = response;
        }

        void disable() {
            enabled = false;
        }

        int calls() {
            return calls.get();
        }

        @Override
        public boolean isEnabled() {
            return enabled;
        }

        @Override
        public String model() {
            return "fake-model";
        }

        @Override
        public Optional<String> complete(String systemPrompt, String userPrompt) {
            calls.incrementAndGet();
            return response.get();
        }
    }
}
