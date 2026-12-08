package HaruIt.domain.auth.listener;

import HaruIt.domain.auth.repository.AuthEmailRateLimitRepository;
import HaruIt.domain.auth.repository.AuthLoginAttemptRepository;
import HaruIt.domain.auth.repository.AuthVerificationChallengeRepository;
import HaruIt.domain.users.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AuthWithdrawalListener {
    private final AuthVerificationChallengeRepository challengeRepository;
    private final AuthEmailRateLimitRepository rateLimitRepository;
    private final AuthLoginAttemptRepository loginAttemptRepository;

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void handle(UserWithdrawnEvent event) {
        String email = event.email();
        challengeRepository.deleteAllByEmail(email);
        // 발송 로그는 남긴다: 지우면 "발송 → 가입 → 탈퇴" 반복으로 하루 발송 제한이 초기화됨
        //   → 1일 지나면 AuthDataCleanupJob이 삭제
        rateLimitRepository.deleteAllByEmail(email);
        loginAttemptRepository.deleteByEmail(email);
    }
}
