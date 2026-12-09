package HaruIt.domain.report.controller;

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

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class ReportApiTest {
    private static final String PASSWORD = "password1234";

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private Cookie session;

    @BeforeEach
    void setUp() throws Exception {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        User user = userRepository.save(new User(unique + "@haruit.test", passwordEncoder.encode(PASSWORD), "유저" + unique));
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
                .andExpect(jsonPath("$.days.length()").value(30));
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
    void 누적_통계() throws Exception {
        mvc.perform(get("/api/report/lifetime").cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recordedDays").value(0));
    }

    @Test
    void 로그인하지_않으면_401() throws Exception {
        mvc.perform(get("/api/report/range").param("from", "2026-11-01").param("to", "2026-11-30"))
                .andExpect(status().isUnauthorized());
    }
}
