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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class ApiPrefixTest {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository userRepository;

    @Test
    void API는_api_prefix로_호출한다() throws Exception {
        User user = saveUser();

        mvc.perform(get("/api/users/me").with(authentication(auth(user.getId()))))
                .andExpect(status().isOk());
    }

    @Test
    void prefix_없는_기존_경로는_404다() throws Exception {
        User user = saveUser();

        mvc.perform(get("/users/me").with(authentication(auth(user.getId()))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("C005"));
    }

    @Test
    void auth_API도_같은_prefix를_쓴다() throws Exception {
        mvc.perform(post("/api/auth/email/send-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("C001"));
    }

    @Test
    void actuator에는_prefix가_붙지_않는다() throws Exception {
        mvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk());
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
