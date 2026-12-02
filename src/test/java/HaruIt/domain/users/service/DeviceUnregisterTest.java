package HaruIt.domain.users.service;

import HaruIt.TestcontainersConfig;
import HaruIt.domain.users.dto.DeviceRegisterRequest;
import HaruIt.domain.users.entity.Platform;
import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.DeviceRepository;
import HaruIt.domain.users.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
class DeviceUnregisterTest {
    @Autowired private UserService userService;
    @Autowired private UserRepository userRepository;
    @Autowired private DeviceRepository deviceRepository;

    @Test
    void 본인_토큰을_해제하면_삭제된다() {
        User user = saveUser();
        String token = registerDevice(user);

        userService.unregisterDevice(user.getId(), token);

        assertThat(deviceRepository.findByToken(token)).isEmpty();
    }

    @Test
    void 다른_사용자의_토큰은_해제되지_않는다() {
        User me = saveUser();
        User other = saveUser();
        String othersToken = registerDevice(other);

        userService.unregisterDevice(me.getId(), othersToken);

        assertThat(deviceRepository.findByToken(othersToken)).isPresent();
    }

    @Test
    void 본인_토큰만_해제되고_같은_사용자의_다른_기기는_유지된다() {
        User user = saveUser();
        String phone = registerDevice(user);
        String tablet = registerDevice(user);

        userService.unregisterDevice(user.getId(), phone);

        assertThat(deviceRepository.findByToken(phone)).isEmpty();
        assertThat(deviceRepository.findByToken(tablet)).isPresent();
    }

    @Test
    void 없는_토큰을_해제해도_예외_없이_끝난다() {
        User user = saveUser();

        assertThatCode(() -> userService.unregisterDevice(user.getId(), "not-registered-" + UUID.randomUUID()))
                .doesNotThrowAnyException();
    }

    private User saveUser() {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.save(new User(unique + "@haruit.test", "encoded-password", "유저" + unique));
    }

    private String registerDevice(User user) {
        String token = "fcm-" + UUID.randomUUID();
        userService.registerDevice(user.getId(), new DeviceRegisterRequest(token, Platform.ANDROID));
        return token;
    }
}
