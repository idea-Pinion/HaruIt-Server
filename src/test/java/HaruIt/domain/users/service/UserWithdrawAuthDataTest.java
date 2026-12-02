package HaruIt.domain.users.service;

import HaruIt.TestcontainersConfig;
import HaruIt.domain.auth.entity.AuthEmailRateLimit;
import HaruIt.domain.auth.entity.AuthEmailSendLog;
import HaruIt.domain.auth.entity.AuthVerificationChallenge;
import HaruIt.domain.auth.repository.AuthEmailRateLimitRepository;
import HaruIt.domain.auth.repository.AuthEmailSendLogRepository;
import HaruIt.domain.auth.repository.AuthVerificationChallengeRepository;
import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
class UserWithdrawAuthDataTest {
    @Autowired private UserService userService;
    @Autowired private UserRepository userRepository;
    @Autowired private AuthVerificationChallengeRepository challengeRepository;
    @Autowired private AuthEmailSendLogRepository sendLogRepository;
    @Autowired private AuthEmailRateLimitRepository rateLimitRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void 탈퇴하면_해당_이메일의_인증_데이터가_삭제된다() {
        User user = saveUser();
        saveAuthData(user.getEmail());
        emailTables().forEach(table -> assertThat(countByEmail(table, user.getEmail())).as(table).isPositive());

        userService.withdraw(user.getId());

        emailTables().forEach(table -> assertThat(countByEmail(table, user.getEmail())).as(table).isZero());
    }

    @Test
    void 탈퇴해도_다른_이메일의_인증_데이터는_유지된다() {
        User user = saveUser();
        User other = saveUser();
        saveAuthData(user.getEmail());
        saveAuthData(other.getEmail());

        userService.withdraw(user.getId());

        emailTables().forEach(table -> assertThat(countByEmail(table, other.getEmail())).as(table).isPositive());
    }

    private User saveUser() {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.save(new User(unique + "@haruit.test", "encoded-password", "유저" + unique));
    }

    private void saveAuthData(String email) {
        challengeRepository.save(new AuthVerificationChallenge(email, "PASSWORD_RESET"));
        sendLogRepository.save(new AuthEmailSendLog(email, Instant.now()));
        rateLimitRepository.save(new AuthEmailRateLimit(email));
    }

    private long countByEmail(String table, String email) {
        return jdbcTemplate.queryForObject(
                "select count(*) from " + table + " where email = ?", Long.class, email);
    }

    private List<String> emailTables() {
        return jdbcTemplate.queryForList("""
            select table_name from information_schema.columns
            where table_schema = database() and column_name = 'email' and table_name <> 'users'
            """, String.class);
    }
}
