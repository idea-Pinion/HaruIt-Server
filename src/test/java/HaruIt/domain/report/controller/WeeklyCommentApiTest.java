package HaruIt.domain.report.controller;

import HaruIt.domain.records.entity.Condition;
import HaruIt.domain.records.entity.Study;
import HaruIt.domain.records.repository.ConditionRepository;
import HaruIt.domain.records.repository.StudyRepository;
import HaruIt.domain.report.repository.WeeklyReportCommentRepository;
import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.UserRepository;
import HaruIt.global.ai.AiClient;
import HaruIt.support.IntegrationTest;
import HaruIt.support.LoginSessions;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class WeeklyCommentApiTest {
    private static final String PASSWORD = "password1234";
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 30);

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private ConditionRepository conditionRepository;
    @Autowired private StudyRepository studyRepository;
    @Autowired private WeeklyReportCommentRepository commentRepository;
    @Autowired private FakeAiClient aiClient;

    private Long userId;
    private Cookie session;

    @BeforeEach
    void setUp() throws Exception {
        aiClient.reset();
        String unique = UUID.randomUUID().toString().substring(0, 8);
        User user = userRepository.save(new User(unique + "@haruit.test", passwordEncoder.encode(PASSWORD), "유저" + unique));
        userId = user.getId();
        session = LoginSessions.login(mvc, user.getEmail(), PASSWORD);
    }

    @Test
    void 기록이_없으면_AI를_부르지_않고_NO_DATA() throws Exception {
        requestComment()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NO_DATA"))
                .andExpect(jsonPath("$.comment").doesNotExist());

        assertThat(aiClient.calls()).isZero();
    }

    @Test
    void 코멘트를_생성하고_같은_기록이면_저장된_코멘트를_재사용한다() throws Exception {
        conditionRepository.save(new Condition(userId, MONDAY, 4, null));

        requestComment()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weekStart").value("2026-11-30"))
                .andExpect(jsonPath("$.status").value("READY"))
                .andExpect(jsonPath("$.comment").value("이번 주도 잘 기록했어요."));
        requestComment()
                .andExpect(jsonPath("$.status").value("READY"));

        assertThat(aiClient.calls()).isEqualTo(1);
        assertThat(commentRepository.findByUserIdAndWeekStart(userId, MONDAY)).isPresent();
    }

    @Test
    void 기록이_바뀌면_다시_생성해_덮어쓴다() throws Exception {
        conditionRepository.save(new Condition(userId, MONDAY, 4, null));
        requestComment().andExpect(jsonPath("$.status").value("READY"));

        studyRepository.save(new Study(userId, MONDAY.plusDays(1), "수학", 90));
        aiClient.respond(() -> Optional.of("공부 기록이 늘었어요."));
        requestComment().andExpect(jsonPath("$.comment").value("공부 기록이 늘었어요."));

        assertThat(aiClient.calls()).isEqualTo(2);
        assertThat(commentRepository.findByUserIdAndWeekStart(userId, MONDAY))
                .get().extracting("comment").isEqualTo("공부 기록이 늘었어요.");
    }

    @Test
    void AI_호출이_실패하면_UNAVAILABLE이고_저장하지_않는다() throws Exception {
        conditionRepository.save(new Condition(userId, MONDAY, 4, null));
        aiClient.respond(Optional::empty);

        requestComment()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNAVAILABLE"))
                .andExpect(jsonPath("$.comment").doesNotExist());

        assertThat(commentRepository.findByUserIdAndWeekStart(userId, MONDAY)).isEmpty();
    }

    @Test
    void 의료_표현이_섞인_응답은_버린다() throws Exception {
        conditionRepository.save(new Condition(userId, MONDAY, 2, null));
        aiClient.respond(() -> Optional.of("불면증일 수 있어요."));

        requestComment().andExpect(jsonPath("$.status").value("UNAVAILABLE"));

        assertThat(commentRepository.findByUserIdAndWeekStart(userId, MONDAY)).isEmpty();
    }

    @Test
    void AI가_꺼져_있으면_UNAVAILABLE() throws Exception {
        conditionRepository.save(new Condition(userId, MONDAY, 4, null));
        aiClient.disable();

        requestComment().andExpect(jsonPath("$.status").value("UNAVAILABLE"));

        assertThat(aiClient.calls()).isZero();
    }

    @Test
    void 월요일이_아니면_400() throws Exception {
        mvc.perform(get("/api/report/weekly/comment").cookie(session).param("weekStart", "2026-12-01"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 로그인하지_않으면_401() throws Exception {
        mvc.perform(get("/api/report/weekly/comment").param("weekStart", "2026-11-30"))
                .andExpect(status().isUnauthorized());
    }

    private ResultActions requestComment() throws Exception {
        return mvc.perform(get("/api/report/weekly/comment").cookie(session).param("weekStart", MONDAY.toString()));
    }

    // @SpringBootTest가 중첩 @TestConfiguration을 자동으로 읽는다. @Primary라 실제 OpenAI 클라이언트 대신 주입됨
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
            response = () -> Optional.of("이번 주도 잘 기록했어요.");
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
