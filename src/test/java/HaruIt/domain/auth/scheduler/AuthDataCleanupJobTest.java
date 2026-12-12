package HaruIt.domain.auth.scheduler;

import HaruIt.domain.auth.entity.AuthEmailRateLimit;
import HaruIt.domain.auth.entity.AuthEmailSendLog;
import HaruIt.domain.auth.entity.AuthVerificationChallenge;
import HaruIt.domain.auth.repository.AuthEmailRateLimitRepository;
import HaruIt.domain.auth.repository.AuthEmailSendLogRepository;
import HaruIt.domain.auth.repository.AuthLoginAttemptRepository;
import HaruIt.domain.auth.repository.AuthVerificationChallengeRepository;
import HaruIt.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
class AuthDataCleanupJobTest {
    private static final Instant NOW = Instant.now().truncatedTo(ChronoUnit.SECONDS);

    @Autowired private AuthDataCleanupJob job;
    @Autowired private AuthEmailSendLogRepository sendLogRepository;
    @Autowired private AuthVerificationChallengeRepository challengeRepository;
    @Autowired private AuthEmailRateLimitRepository rateLimitRepository;
    @Autowired private AuthLoginAttemptRepository loginAttemptRepository;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private TransactionTemplate transactionTemplate;

    @Test
    void 하루_지난_발송_로그는_회원_비회원_구분_없이_삭제되고_하루_이내_로그는_남는다() {
        String email = newEmail();
        sendLogRepository.save(new AuthEmailSendLog(email, NOW.minus(Duration.ofDays(2))));
        sendLogRepository.save(new AuthEmailSendLog(email, NOW.minus(Duration.ofHours(1))));

        job.cleanup(NOW);

        assertThat(count("auth_email_send_logs", email)).isEqualTo(1);
    }

    @Test
    void 발송_로그가_모두_사라진_이메일의_발송_제한_행은_삭제된다() {
        String expired = newEmail();
        String recent = newEmail();
        sendLogRepository.save(new AuthEmailSendLog(expired, NOW.minus(Duration.ofDays(2))));
        sendLogRepository.save(new AuthEmailSendLog(recent, NOW.minus(Duration.ofMinutes(10))));
        rateLimitRepository.save(new AuthEmailRateLimit(expired));
        rateLimitRepository.save(new AuthEmailRateLimit(recent));

        job.cleanup(NOW);

        assertThat(count("auth_email_rate_limits", expired)).isZero();
        assertThat(count("auth_email_rate_limits", recent)).isEqualTo(1);
    }

    @Test
    void 만료된_지_하루가_지난_인증_정보만_삭제된다() {
        String expiredCode = newEmail();
        String validCode = newEmail();
        String validResetToken = newEmail();
        saveChallenge(expiredCode, NOW.minus(Duration.ofDays(2)), null);
        saveChallenge(validCode, NOW.plus(Duration.ofMinutes(5)), null);
        saveChallenge(validResetToken, NOW.minus(Duration.ofDays(2)), NOW.plus(Duration.ofMinutes(10)));

        job.cleanup(NOW);

        assertThat(count("auth_verification_challenges", expiredCode)).isZero();
        assertThat(count("auth_verification_challenges", validCode)).isEqualTo(1);
        assertThat(count("auth_verification_challenges", validResetToken)).isEqualTo(1);
    }

    @Test
    void 집계_구간과_잠금이_끝난_로그인_실패_기록만_삭제된다() {
        String old = newEmail();
        String recent = newEmail();
        String stillLocked = newEmail();
        Instant oldTime = NOW.minus(Duration.ofHours(1));
        recordFailure(old, oldTime, oldTime.plus(Duration.ofMinutes(15)));
        recordFailure(recent, NOW, NOW.plus(Duration.ofMinutes(15)));
        for (int i = 0; i < 5; i++)
            recordFailure(stillLocked, oldTime, NOW.plus(Duration.ofMinutes(10)));

        job.cleanup(NOW);

        assertThat(count("auth_login_attempts", old)).isZero();
        assertThat(count("auth_login_attempts", recent)).isEqualTo(1);
        assertThat(count("auth_login_attempts", stillLocked)).isEqualTo(1);
    }

    private void recordFailure(String email, Instant at, Instant lockUntil) {
        transactionTemplate.executeWithoutResult(tx -> loginAttemptRepository.recordFailure(
                email, at, at.minus(Duration.ofMinutes(15)), 5, lockUntil));
    }

    private void saveChallenge(String email, Instant codeExpiresAt, Instant resetTokenExpiresAt) {
        AuthVerificationChallenge challenge = new AuthVerificationChallenge(email, "PASSWORD_RESET");
        challenge.issueCode("code-hash", codeExpiresAt);
        if (resetTokenExpiresAt != null) {
            challenge.issueResetToken(UUID.randomUUID().toString().replace("-", ""), resetTokenExpiresAt);
        }
        challengeRepository.save(challenge);
    }

    private long count(String table, String email) {
        return jdbcTemplate.queryForObject(
                "select count(*) from " + table + " where email = ?", Long.class, email);
    }

    private static String newEmail() {
        return UUID.randomUUID().toString().substring(0, 8) + "@haruit.test";
    }
}
