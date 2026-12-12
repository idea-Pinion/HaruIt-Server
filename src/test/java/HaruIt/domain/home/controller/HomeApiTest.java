package HaruIt.domain.home.controller;

import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.UserRepository;
import HaruIt.support.IntegrationTest;
import HaruIt.support.LoginSessions;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class HomeApiTest {
    private static final String PASSWORD = "password1234";

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private Clock clock;

    @Test
    void 오늘의_응원_문구() throws Exception {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        User user = userRepository.save(new User(unique + "@haruit.test", passwordEncoder.encode(PASSWORD), "유저" + unique));
        Cookie session = LoginSessions.login(mvc, user.getEmail(), PASSWORD);

        mvc.perform(get("/api/home/message").cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value(LocalDate.now(clock).toString()))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.aiGenerated").isBoolean());
    }

    @Test
    void 로그인하지_않으면_401() throws Exception {
        mvc.perform(get("/api/home/message"))
                .andExpect(status().isUnauthorized());
    }
}
