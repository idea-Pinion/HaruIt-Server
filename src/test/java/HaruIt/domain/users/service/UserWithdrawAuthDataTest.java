package HaruIt.domain.users.service;

import HaruIt.domain.auth.entity.AuthEmailRateLimit;
import HaruIt.domain.auth.entity.AuthEmailSendLog;
import HaruIt.domain.auth.entity.AuthVerificationChallenge;
import HaruIt.domain.auth.repository.AuthEmailRateLimitRepository;
import HaruIt.domain.auth.repository.AuthEmailSendLogRepository;
import HaruIt.domain.auth.repository.AuthLoginAttemptRepository;
import HaruIt.domain.auth.repository.AuthVerificationChallengeRepository;
import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.UserRepository;
import HaruIt.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
class UserWithdrawAuthDataTest {
    /** 탈퇴해도 남기는 테이블: 발송 로그는 발송 제한 유지를 위해 1일 보관 후 정리 작업이 삭제 (#43) */
    private static final Set<String> RETAINED_TABLES = Set.of("auth_email_send_logs");

    @Autowired private UserService userService;
    @Autowired private UserRepository userRepository;
    @Autowired private AuthVerificationChallengeRepository challengeRepository;
    @Autowired private AuthEmailSendLogRepository sendLogRepository;
    @Autowired private AuthEmailRateLimitRepository rateLimitRepository;
    @Autowired private AuthLoginAttemptRepository loginAttemptRepository;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private TransactionTemplate transactionTemplate;

    @Test
    void 탈퇴하면_해당_이메일의_인증_데이터가_삭제된다() {
        User user = saveUser();
        saveAuthData(user.getEmail());
        emailTables().forEach(table -> assertThat(countByEmail(table, user.getEmail())).as(table).isPositive());

        userService.withdraw(user.getId());

        emailTables().stream()
                .filter(table -> !RETAINED_TABLES.contains(table))
                .forEach(table -> assertThat(countByEmail(table, user.getEmail())).as(table).isZero());
    }

    @Test
    void 탈퇴해도_발송_로그는_남아_발송_제한이_초기화되지_않는다() {
        User user = saveUser();
        saveAuthData(user.getEmail());

        userService.withdraw(user.getId());

        assertThat(countByEmail("auth_email_send_logs", user.getEmail())).isPositive();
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
        Instant now = Instant.now();
        transactionTemplate.executeWithoutResult(tx ->
                loginAttemptRepository.recordFailure(email, now, now.minusSeconds(900), 5, now.plusSeconds(900)));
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
