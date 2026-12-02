package HaruIt.domain.users.controller;

import HaruIt.TestcontainersConfig;
import HaruIt.domain.users.dto.DeviceRegisterRequest;
import HaruIt.domain.users.entity.Platform;
import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.DeviceRepository;
import HaruIt.domain.users.repository.UserRepository;
import HaruIt.domain.users.service.UserService;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
class DeviceUnregisterApiTest {
    @Autowired private MockMvc mvc;
    @Autowired private UserService userService;
    @Autowired private UserRepository userRepository;
    @Autowired private DeviceRepository deviceRepository;

    @Test
    void 본인_토큰_해제_요청은_204를_반환하고_삭제된다() throws Exception {
        User user = saveUser();
        String token = "fcm-" + UUID.randomUUID();
        userService.registerDevice(user.getId(), new DeviceRegisterRequest(token, Platform.ANDROID));

        mvc.perform(delete("/users/me/devices")
                        .with(authentication(auth(user.getId())))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + token + "\"}"))
                .andExpect(status().isNoContent());

        assertThat(deviceRepository.findByToken(token)).isEmpty();
    }

    @Test
    void 빈_토큰은_400을_반환한다() throws Exception {
        mvc.perform(delete("/users/me/devices")
                        .with(authentication(auth(1L)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"\"}"))
                .andExpect(status().isBadRequest());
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
