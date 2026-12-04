package HaruIt.global.exception;

import HaruIt.TestcontainersConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
class ProblemDetailResponseTest {
    @Autowired private MockMvc mvc;

    @Test
    void 요청값_검증에_실패하면_400_C001과_필드별_에러를_반환한다() throws Exception {
        mvc.perform(post("/records/study").with(authentication(auth())).with(csrf())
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
        mvc.perform(post("/records/study").with(authentication(auth())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("C002"));
    }

    @Test
    void 비즈니스_예외는_ErrorCode의_상태와_코드로_응답한다() throws Exception {
        // 실행 중인 타이머가 없는 사용자 → TIMER_NOT_RUNNING
        mvc.perform(post("/timer/stop").with(authentication(auth())).with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TM002"))
                .andExpect(jsonPath("$.title").value("TIMER_NOT_RUNNING"));
    }

    @Test
    void 없는_API는_404_C005다() throws Exception {
        mvc.perform(get("/not-exists").with(authentication(auth())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("C005"));
    }

    private Authentication auth() {
        Long userId = ThreadLocalRandom.current().nextLong(1_000_000_000L, Long.MAX_VALUE);
        return new UsernamePasswordAuthenticationToken(userId, null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
    }
}
