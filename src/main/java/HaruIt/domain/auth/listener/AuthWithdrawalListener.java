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
    private final AuthEmailRateLimitRepository rateLimitRepository;

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void handle(UserWithdrawnEvent event) {
        String email = event.email();
        challengeRepository.deleteAllByEmail(email);
        rateLimitRepository.deleteAllByEmail(email);
    }
}
