package HaruIt.domain.auth.controller;

import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.UserRepository;
import HaruIt.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class LoginAttemptApiTest {
    private static final String PASSWORD = "password1234";
    private static final String WRONG = "wrongpassword";

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void 다섯_번_실패하면_올바른_비밀번호여도_429_A009다() throws Exception {
        User user = saveUser();
        for (int i = 0; i < 5; i++)
            login(user.getEmail(), WRONG).andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("A008"));

        login(user.getEmail(), PASSWORD)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("A009"));
    }

    @Test
    void 없는_이메일도_똑같이_잠겨서_잠금으로_가입_여부를_알_수_없다() throws Exception {
        String email = UUID.randomUUID().toString().substring(0, 8) + "@haruit.test";
        for (int i = 0; i < 5; i++)
            login(email, WRONG).andExpect(status().isUnauthorized());

        login(email, WRONG)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("A009"));
    }

    @Test
    void 로그인에_성공하면_실패_횟수가_초기화된다() throws Exception {
        User user = saveUser();
        for (int i = 0; i < 4; i++)
            login(user.getEmail(), WRONG).andExpect(status().isUnauthorized());
        login(user.getEmail(), PASSWORD).andExpect(status().isOk());

        for (int i = 0; i < 4; i++)
            login(user.getEmail(), WRONG).andExpect(status().isUnauthorized());
        login(user.getEmail(), PASSWORD).andExpect(status().isOk());
    }

    @Test
    void 대소문자만_바꿔도_같은_이메일로_집계된다() throws Exception {
        User user = saveUser();
        for (int i = 0; i < 5; i++)
            login(user.getEmail().toUpperCase(), WRONG).andExpect(status().isUnauthorized());

        login(user.getEmail(), PASSWORD).andExpect(status().isTooManyRequests());
    }

    @Test
    void 잠금_시간이_지나면_다시_로그인할_수_있다() throws Exception {
        User user = saveUser();
        for (int i = 0; i < 5; i++)
            login(user.getEmail(), WRONG).andExpect(status().isUnauthorized());
        login(user.getEmail(), PASSWORD).andExpect(status().isTooManyRequests()); // 실제로 잠겼는지 먼저 확인

        jdbcTemplate.update("update auth_login_attempts set locked_until = '2000-01-01 00:00:00' where email = ?",
                user.getEmail());

        login(user.getEmail(), PASSWORD).andExpect(status().isOk());
    }

    @Test
    void 너무_긴_이메일은_400이다() throws Exception {
        String longEmail = "a".repeat(60) + "@" + "b".repeat(200) + ".com";
        login(longEmail, WRONG).andExpect(status().isBadRequest());
    }

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"));
    }

    private User saveUser() {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.save(new User(unique + "@haruit.test", passwordEncoder.encode(PASSWORD), "유저" + unique));
    }
}
