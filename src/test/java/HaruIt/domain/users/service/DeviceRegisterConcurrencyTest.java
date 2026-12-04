package HaruIt.domain.users.service;

import HaruIt.TestcontainersConfig;
import HaruIt.domain.users.dto.DeviceRegisterRequest;
import HaruIt.domain.users.entity.Platform;
import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.UserRepository;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import HaruIt.support.ConcurrentRunner;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
class DeviceRegisterConcurrencyTest {
    @Autowired private UserService userService;
    @Autowired private UserRepository userRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void 같은_토큰을_동시에_등록해도_모두_성공하고_한_건만_저장된다() throws Exception {
        User user = saveUser();
        String token = newToken();

        List<Throwable> errors = ConcurrentRunner.run(10,
                i -> userService.registerDevice(user.getId(), new DeviceRegisterRequest(token, Platform.ANDROID)));

        assertThat(errors).isEmpty();
        assertThat(countByToken(token)).isEqualTo(1);
    }

    @Test
    void 다른_사용자가_같은_토큰을_등록하면_소유자와_플랫폼이_바뀐다() {
        User before = saveUser();
        User after = saveUser();
        String token = newToken();
        userService.registerDevice(before.getId(), new DeviceRegisterRequest(token, Platform.ANDROID));

        userService.registerDevice(after.getId(), new DeviceRegisterRequest(token, Platform.IOS));

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "select user_id, platform from device where token = ?", token);
        assertThat(((Number) row.get("user_id")).longValue()).isEqualTo(after.getId());
        assertThat(row.get("platform")).isEqualTo("IOS");
        assertThat(countByToken(token)).isEqualTo(1);
    }

    @Test
    void 없는_사용자는_등록할_수_없다() {
        String token = newToken();

        assertThatThrownBy(() -> userService.registerDevice(-1L, new DeviceRegisterRequest(token, Platform.ANDROID)))
                .isInstanceOfSatisfying(CustomException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_FOUND));
        assertThat(countByToken(token)).isZero();
    }

    private long countByToken(String token) {
        return jdbcTemplate.queryForObject("select count(*) from device where token = ?", Long.class, token);
    }

    private User saveUser() {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.save(new User(unique + "@haruit.test", "encoded-password", "유저" + unique));
    }

    private static String newToken() {
        return "fcm-" + UUID.randomUUID();
    }
}
