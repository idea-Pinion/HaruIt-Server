package HaruIt.global.exception;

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
import java.util.concurrent.ThreadLocalRandom;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class ProblemDetailResponseTest {
    @Autowired private UserRepository userRepository;
    @Autowired private MockMvc mvc;

    @Test
    void 요청값_검증에_실패하면_400_C001과_필드별_에러를_반환한다() throws Exception {
        mvc.perform(post("/api/records/study").with(authentication(auth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studyDate\":\"2026-11-10\",\"subject\":\"수학\",\"minutes\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("C001"))
                .andExpect(jsonPath("$.title").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors[0].field").value("minutes"));
    }

    @Test
    void 요청_본문을_읽을_수_없으면_400_C002다() throws Exception {
        mvc.perform(post("/api/records/study").with(authentication(auth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("C002"));
    }

    @Test
    void 비즈니스_예외는_ErrorCode의_상태와_코드로_응답한다() throws Exception {
        User user = userRepository.save(new User(
                UUID.randomUUID().toString().substring(0, 8) + "@haruit.test", "encoded-password", "유저"));

        mvc.perform(post("/api/timer/stop").with(authentication(auth(user.getId()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TM002"))
                .andExpect(jsonPath("$.title").value("TIMER_NOT_RUNNING"));
    }

    private Authentication auth() {
        return auth(ThreadLocalRandom.current().nextLong(1_000_000_000L, Long.MAX_VALUE));
    }

    private Authentication auth(Long userId) {
        return new UsernamePasswordAuthenticationToken(userId, null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
    }
}
