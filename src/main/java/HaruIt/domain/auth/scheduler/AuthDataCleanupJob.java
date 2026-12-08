package HaruIt.domain.auth.scheduler;

import HaruIt.domain.auth.Service.LoginAttemptService;
import HaruIt.domain.auth.repository.AuthEmailRateLimitRepository;
import HaruIt.domain.auth.repository.AuthEmailSendLogRepository;
import HaruIt.domain.auth.repository.AuthLoginAttemptRepository;
import HaruIt.domain.auth.repository.AuthVerificationChallengeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuthDataCleanupJob {
    static final Duration RETENTION = Duration.ofDays(1);

    private final AuthEmailSendLogRepository sendLogRepository;
    private final AuthVerificationChallengeRepository challengeRepository;
    private final AuthEmailRateLimitRepository rateLimitRepository;
    private final AuthLoginAttemptRepository loginAttemptRepository;
    private final Clock clock;

    @Scheduled(cron = "0 0 4 * * *", zone = "Asia/Seoul")
    @Transactional
    public void run() {
        cleanup(clock.instant());
    }

    @Transactional
    public void cleanup(Instant now) {
        Instant before = now.minus(RETENTION);
        int sendLogs = sendLogRepository.deleteAllSentBefore(before);
        int challenges = challengeRepository.deleteAllExpiredBefore(before);
        int rateLimits = rateLimitRepository.deleteAllWithoutSendLogs();
        int loginAttempts = loginAttemptRepository.deleteAllExpired(now.minus(LoginAttemptService.WINDOW), now);
        log.info("[auth-cleanup] 발송 로그 {}건, 인증 정보 {}건, 발송 제한 {}건, 로그인 실패 기록 {}건 삭제 (기준 {})",
                sendLogs, challenges, rateLimits, loginAttempts, before);
    }
}
