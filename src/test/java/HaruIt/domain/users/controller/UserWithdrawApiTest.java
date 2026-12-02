package HaruIt.domain.users.controller;

import HaruIt.TestcontainersConfig;
import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 회원 탈퇴 시 세션 무효화 검증
 * - 로그인(AuthController)과 같은 방식으로 세션에 SecurityContext를 넣어 실제 세션 인증 흐름을 재현한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
class UserWithdrawApiTest {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository userRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void 탈퇴하면_세션이_무효화되어_같은_세션으로_요청하면_401이다() throws Exception {
        User user = saveUser();
        MockHttpSession session = loggedInSession(user.getId());
        // 사전 조건: 이 세션으로 인증된 요청이 실제로 통과하는지 확인
        mvc.perform(get("/users/me").session(session))
                .andExpect(status().isOk());

        mvc.perform(delete("/users/me").session(session).with(csrf()))
                .andExpect(status().isNoContent());

        assertThat(session.isInvalid()).isTrue();
        mvc.perform(get("/users/me").session(session))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 탈퇴한_세션으로_기록을_생성할_수_없다() throws Exception {
        User user = saveUser();
        Long userId = user.getId();
        MockHttpSession session = loggedInSession(userId);

        mvc.perform(delete("/users/me").session(session).with(csrf()))
                .andExpect(status().isNoContent());

        mvc.perform(post("/records/study").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studyDate\":\"2026-12-01\",\"subject\":\"수학\",\"minutes\":30}"))
                .andExpect(status().isUnauthorized());
        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from study where user_id = ?", Long.class, userId)).isZero();
    }

    /** AuthController.login()과 같은 형태(principal = userId)로 세션에 인증 정보를 저장한다. */
    private MockHttpSession loggedInSession(Long userId) {
        SecurityContext context = new SecurityContextImpl(new UsernamePasswordAuthenticationToken(
                userId, null, List.of(new SimpleGrantedAuthority("ROLE_USER"))));
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        return session;
    }

    private User saveUser() {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.save(new User(unique + "@haruit.test", "encoded-password", "유저" + unique));
    }
}
