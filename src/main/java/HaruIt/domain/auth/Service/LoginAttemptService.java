package HaruIt.domain.auth.Service;

import HaruIt.domain.auth.repository.AuthLoginAttemptRepository;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class LoginAttemptService {
    public static final int MAX_FAILURES = 5;
    public static final Duration WINDOW = Duration.ofMinutes(15);
    public static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private final AuthLoginAttemptRepository repository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public void checkNotLocked(String email) {
        Instant now = clock.instant();
        repository.findById(key(email))
                .filter(attempt -> attempt.isLocked(now))
                .ifPresent(attempt -> {
                    throw new CustomException(ErrorCode.LOGIN_LOCKED);
                });
    }

    @Transactional
    public void recordAttempt(String email) {
        Instant now = clock.instant();
        repository.recordFailure(key(email), now, now.minus(WINDOW), MAX_FAILURES + 1, now.plus(LOCK_DURATION));
    }

    @Transactional
    public void reset(String email) {
        repository.deleteByEmail(key(email));
    }

    static String key(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
