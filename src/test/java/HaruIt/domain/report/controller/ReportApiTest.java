package HaruIt.domain.report.controller;

import HaruIt.domain.records.entity.Sleep;
import HaruIt.domain.records.repository.SleepRepository;
import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.UserRepository;
import HaruIt.support.IntegrationTest;
import HaruIt.support.LoginSessions;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.hamcrest.Matchers.startsWith;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class ReportApiTest {
    private static final String PASSWORD = "password1234";

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private SleepRepository sleepRepository;

    private Long userId;
    private Cookie session;

    @BeforeEach
    void setUp() throws Exception {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        User user = userRepository.save(new User(unique + "@haruit.test", passwordEncoder.encode(PASSWORD), "유저" + unique));
        userId = user.getId();
        session = LoginSessions.login(mvc, user.getEmail(), PASSWORD);
    }

    @Test
    void 주간_리포트() throws Exception {
        mvc.perform(get("/api/report/weekly").cookie(session).param("weekStart", "2026-11-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days.length()").value(7));
    }

    @Test
    void 기간별_조회() throws Exception {
        mvc.perform(get("/api/report/range").cookie(session)
                        .param("from", "2026-11-01")
                        .param("to", "2026-11-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days.length()").value(30))
                .andExpect(jsonPath("$.sleeps").isArray())
                .andExpect(jsonPath("$.sleeps.length()").value(0));
    }

    @Test
    void 기간별_조회에_수면_패턴이_포함된다() throws Exception {
        sleepRepository.save(new Sleep(userId, LocalDateTime.of(2026, 11, 2, 23, 30), LocalDateTime.of(2026, 11, 3, 6, 30)));

        mvc.perform(get("/api/report/range").cookie(session)
                        .param("from", "2026-11-01")
                        .param("to", "2026-11-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sleeps.length()").value(1))
                .andExpect(jsonPath("$.sleeps[0].sleepDate").value("2026-11-03"))
                .andExpect(jsonPath("$.sleeps[0].bedTime").value(startsWith("2026-11-02T23:30")))
                .andExpect(jsonPath("$.sleeps[0].wakeTime").value(startsWith("2026-11-03T06:30")))
                .andExpect(jsonPath("$.sleeps[0].sleepMinutes").value(420))
                .andExpect(jsonPath("$.days[2].sleepMinutes").value(420));
    }

    @Test
    void 기간별_조회_파라미터가_없거나_역순이면_400() throws Exception {
        mvc.perform(get("/api/report/range").cookie(session).param("from", "2026-11-01"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/report/range").cookie(session)
                        .param("from", "2026-11-30")
                        .param("to", "2026-11-01"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 로그인하지_않으면_401() throws Exception {
        mvc.perform(get("/api/report/range").param("from", "2026-11-01").param("to", "2026-11-30"))
                .andExpect(status().isUnauthorized());
    }
}
