package HaruIt.domain.auth.listener;

import HaruIt.domain.auth.repository.AuthEmailRateLimitRepository;
import HaruIt.domain.auth.repository.AuthEmailSendLogRepository;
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
    private final AuthEmailSendLogRepository sendLogRepository;
    private final AuthEmailRateLimitRepository rateLimitRepository;

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void handle(UserWithdrawnEvent event) {
        String email = event.email();
        challengeRepository.deleteAllByEmail(email);   // 비밀번호 재설정 인증 정보 등
        sendLogRepository.deleteAllByEmail(email);      // 인증 메일 발송 기록
        rateLimitRepository.deleteAllByEmail(email);    // 발송 제한 잠금용 행
    }
}
