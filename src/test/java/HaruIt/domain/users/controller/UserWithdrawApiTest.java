package HaruIt.domain.users.controller;

import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.UserRepository;
import HaruIt.support.IntegrationTest;
import HaruIt.support.LoginSessions;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 회원 탈퇴 시 세션 무효화 검증 (#37, #41)
 * - 실제 로그인 API로 만든 세션(Spring Session JDBC)으로 검증한다.
 */
@IntegrationTest
class UserWithdrawApiTest {
    private static final String PASSWORD = "password1234";

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void 탈퇴하면_세션이_무효화되어_같은_세션으로_요청하면_401이다() throws Exception {
        User user = saveUser();
        Cookie session = LoginSessions.login(mvc, user.getEmail(), PASSWORD);
        mvc.perform(get("/api/users/me").cookie(session))
                .andExpect(status().isOk());

        mvc.perform(delete("/api/users/me").cookie(session))
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge(LoginSessions.SESSION_COOKIE, 0));

        mvc.perform(get("/api/users/me").cookie(session))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 탈퇴하면_다른_기기의_세션도_무효화된다() throws Exception {
        User user = saveUser();
        Cookie phone = LoginSessions.login(mvc, user.getEmail(), PASSWORD);
        Cookie laptop = LoginSessions.login(mvc, user.getEmail(), PASSWORD);
        mvc.perform(get("/api/users/me").cookie(laptop))
                .andExpect(status().isOk());

        mvc.perform(delete("/api/users/me").cookie(phone))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/users/me").cookie(laptop))
                .andExpect(status().isUnauthorized());
        assertThat(sessionCount(user.getId())).isZero();
    }

    @Test
    void 탈퇴한_세션으로_기록을_생성할_수_없다() throws Exception {
        User user = saveUser();
        Long userId = user.getId();
        Cookie phone = LoginSessions.login(mvc, user.getEmail(), PASSWORD);
        Cookie laptop = LoginSessions.login(mvc, user.getEmail(), PASSWORD);

        mvc.perform(delete("/api/users/me").cookie(phone))
                .andExpect(status().isNoContent());

        mvc.perform(post("/api/records/study").cookie(laptop)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studyDate\":\"2026-12-01\",\"subject\":\"수학\",\"minutes\":30}"))
                .andExpect(status().isUnauthorized());
        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from study where user_id = ?", Long.class, userId)).isZero();
    }

    private long sessionCount(Long userId) {
        return jdbcTemplate.queryForObject(
                "select count(*) from SPRING_SESSION where PRINCIPAL_NAME = ?", Long.class, String.valueOf(userId));
    }

    private User saveUser() {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.save(new User(unique + "@haruit.test", passwordEncoder.encode(PASSWORD), "유저" + unique));
    }
}
