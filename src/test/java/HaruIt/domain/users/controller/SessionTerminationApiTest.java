package HaruIt.domain.users.controller;

import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.UserRepository;
import HaruIt.support.IntegrationTest;
import HaruIt.support.LoginSessions;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class SessionTerminationApiTest {
    private static final String PASSWORD = "password1234";
    private static final String NEW_PASSWORD = "newpassword5678";

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void 로그인하면_세션이_DB에_사용자_id로_저장된다() throws Exception {
        User user = saveUser();

        LoginSessions.login(mvc, user.getEmail(), PASSWORD);

        assertThat(sessionCount(user.getId())).isEqualTo(1);
    }

    @Test
    void 비밀번호를_변경하면_현재_기기는_새_세션_ID로_유지되고_다른_기기와_기존_쿠키는_로그아웃된다() throws Exception {
        User user = saveUser();
        Cookie phone = LoginSessions.login(mvc, user.getEmail(), PASSWORD);
        Cookie laptop = LoginSessions.login(mvc, user.getEmail(), PASSWORD);

        MvcResult result = mvc.perform(patch("/api/users/me/password").cookie(phone)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"" + PASSWORD + "\",\"newPassword\":\"" + NEW_PASSWORD + "\"}"))
                .andExpect(status().isNoContent())
                .andReturn();
        Cookie rotated = new Cookie(LoginSessions.SESSION_COOKIE,
                result.getResponse().getCookie(LoginSessions.SESSION_COOKIE).getValue());

        mvc.perform(get("/api/users/me").cookie(rotated))
                .andExpect(status().isOk());
        mvc.perform(get("/api/users/me").cookie(phone))   // 탈취됐을 수 있는 기존 쿠키
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users/me").cookie(laptop))
                .andExpect(status().isUnauthorized());
        assertThat(sessionCount(user.getId())).isEqualTo(1);
    }

    @Test
    void 로그아웃하면_현재_세션만_끝나고_다른_기기는_유지된다() throws Exception {
        User user = saveUser();
        Cookie phone = LoginSessions.login(mvc, user.getEmail(), PASSWORD);
        Cookie laptop = LoginSessions.login(mvc, user.getEmail(), PASSWORD);

        mvc.perform(post("/api/auth/logout").cookie(phone))
                .andExpect(status().isOk())
                .andExpect(cookie().maxAge(LoginSessions.SESSION_COOKIE, 0));

        mvc.perform(get("/api/users/me").cookie(phone))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users/me").cookie(laptop))
                .andExpect(status().isOk());
    }

    @Test
    void 세션_쿠키는_HttpOnly_SameSite_Lax로_발급된다() throws Exception {
        User user = saveUser();

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + user.getEmail() + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, allOf(
                        containsString("SESSION="),
                        containsString("HttpOnly"),
                        containsString("SameSite=Lax"))));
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
