package HaruIt.global.config;

import HaruIt.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class SwaggerDocsTest {
    @Autowired private MockMvc mvc;

    @Test
    void 비로그인으로_API_문서를_조회할_수_있다() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("HaruIt API"));
    }

    @Test
    void API_문서에는_api_prefix가_붙은_경로가_나온다() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/users/me']").exists())
                .andExpect(jsonPath("$.paths['/users/me']").doesNotExist());
    }

    @Test
    void API_문서_경로에는_api_prefix가_붙지_않는다() throws Exception {
        // 비로그인이면 404 전에 401이 나므로 로그인 상태로 확인
        var auth = new UsernamePasswordAuthenticationToken(1L, null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));

        mvc.perform(get("/api/v3/api-docs").with(authentication(auth)))
                .andExpect(status().isNotFound());
    }

    @Test
    void 비로그인으로_Swagger_UI를_열_수_있다() throws Exception {
        mvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
