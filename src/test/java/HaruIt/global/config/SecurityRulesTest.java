package HaruIt.global.config;

import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.UserRepository;
import HaruIt.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class SecurityRulesTest {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository userRepository;

    @Test
    void 비로그인으로_보호된_API를_호출하면_401이다() throws Exception {
        mvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("C011"))
                .andExpect(jsonPath("$.title").value("UNAUTHENTICATED"));
    }

    @Test
    void 로그인하면_보호된_API를_호출할_수_있다() throws Exception {
        User user = saveUser();

        mvc.perform(get("/api/users/me").with(authentication(auth(user.getId()))))
                .andExpect(status().isOk());
    }

    @Test
    void 비로그인으로도_liveness_readiness_프로브는_200이다() throws Exception {
        mvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/actuator/health/readiness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void 비로그인으로_health_외_actuator_엔드포인트는_401이다() throws Exception {
        mvc.perform(get("/actuator/info"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("C011"));
    }

    @Test
    void CSRF_토큰_없이도_상태를_바꾸는_요청을_처리한다() throws Exception {
        mvc.perform(post("/api/timer/start")
                        .with(authentication(auth(newUserId())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject\":\"수학\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void 허용되지_않은_Origin의_상태_변경_요청은_403이다() throws Exception {
        mvc.perform(post("/api/timer/start")
                        .with(authentication(auth(newUserId())))
                        .header("Origin", "https://evil.example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject\":\"수학\"}"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("C010"))
                .andExpect(jsonPath("$.title").value("FORBIDDEN_ORIGIN"))
                .andExpect(jsonPath("$.detail").value("허용되지 않은 출처의 요청입니다: https://evil.example.com"));
    }

    @Test
    void 허용된_Origin의_상태_변경_요청은_처리한다() throws Exception {
        mvc.perform(post("/api/timer/start")
                        .with(authentication(auth(newUserId())))
                        .header("Origin", "http://localhost:3000")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject\":\"수학\"}"))
                .andExpect(status().isCreated());
    }

    private static Long newUserId() {
        return ThreadLocalRandom.current().nextLong(1_000_000_000L, Long.MAX_VALUE);
    }

    private Authentication auth(Long userId) {
        return new UsernamePasswordAuthenticationToken(userId, null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
    }

    private User saveUser() {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.save(new User(unique + "@haruit.test", "encoded-password", "유저" + unique));
    }

}
