package HaruIt.domain.auth.Service;

import HaruIt.domain.auth.dto.SignupRequestDto;
import HaruIt.domain.auth.event.AuthEmailRequested;
import HaruIt.domain.auth.entity.AuthEmailRateLimit;
import HaruIt.domain.auth.entity.AuthEmailSendLog;
import HaruIt.domain.auth.entity.AuthVerificationChallenge;
import HaruIt.domain.auth.repository.AuthEmailRateLimitRepository;
import HaruIt.domain.auth.repository.AuthEmailSendLogRepository;
import HaruIt.domain.auth.repository.AuthVerificationChallengeRepository;
import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.UserRepository;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.DbErrors;
import HaruIt.global.exception.ErrorCode;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class SignupService {

    private static final String SIGNUP = "SIGNUP";
    private static final String PASSWORD_RESET = "PASSWORD_RESET";
    private static final int MAX_ATTEMPTS = 5;
    private static final int MAX_DAILY_SENDS = 5;
    private static final Duration CODE_TTL = Duration.ofMinutes(5);
    private static final Duration RESET_TOKEN_TTL = Duration.ofMinutes(10);

    private final UserRepository userRepository;
    private final AuthVerificationChallengeRepository challengeRepository;
    private final AuthEmailSendLogRepository sendLogRepository;
    private final AuthEmailRateLimitRepository rateLimitRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom = new SecureRandom();

    public SignupService(
            UserRepository userRepository,
            AuthVerificationChallengeRepository challengeRepository,
            AuthEmailSendLogRepository sendLogRepository,
            AuthEmailRateLimitRepository rateLimitRepository,
            ApplicationEventPublisher eventPublisher,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.challengeRepository = challengeRepository;
        this.sendLogRepository = sendLogRepository;
        this.rateLimitRepository = rateLimitRepository;
        this.eventPublisher = eventPublisher;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public boolean isEmailDuplicate(String email) {
        return userRepository.existsByEmail(email);
    }

    @Transactional
    public void sendAuthCode(String email) {
        if (isEmailDuplicate(email)) {
            throw new CustomException(ErrorCode.EMAIL_ALREADY_EXISTS);
        }

        checkAndRecordSend(email);
        String code = createSixDigitCode();
        AuthVerificationChallenge challenge = getOrCreateChallenge(email, SIGNUP);
        challenge.issueCode(hash(code), Instant.now().plus(CODE_TTL));
        challengeRepository.save(challenge);

        publishMail(email, "하루잇(HaruIt) 이메일 인증번호", code);
    }

    @Transactional(noRollbackFor = CustomException.class)
    public void verifyCode(String email, String code) {
        AuthVerificationChallenge challenge = challengeRepository
                .findForUpdate(email, SIGNUP)
                .orElseThrow(() -> new CustomException(ErrorCode.AUTH_CODE_INVALID));

        if (challenge.isCodeExpired(Instant.now())) {
            challenge.invalidateCode();
            throw new CustomException(ErrorCode.AUTH_CODE_INVALID);
        }

        if (!matchesHash(code, challenge.getCodeHash())) {
            int attempts = challenge.recordFailedAttempt();
            if (attempts >= MAX_ATTEMPTS) {
                challenge.invalidateCode();
                throw new CustomException(ErrorCode.AUTH_CODE_ATTEMPTS_EXCEEDED);
            }
            throw new CustomException(ErrorCode.AUTH_CODE_INVALID);
        }

        challenge.markEmailVerified(Instant.now().plus(CODE_TTL));
    }

    @Transactional
    public void sendResetAuthCode(String email) {
        checkAndRecordSend(email);
        if (!userRepository.existsByEmail(email)) {
            // Do not disclose whether the submitted email has an account.
            return;
        }

        String code = createSixDigitCode();
        AuthVerificationChallenge challenge = getOrCreateChallenge(email, PASSWORD_RESET);
        challenge.issueCode(hash(code), Instant.now().plus(CODE_TTL));
        challengeRepository.save(challenge);

        publishMail(email, "하루잇(HaruIt) 비밀번호 재설정 인증번호", code);
    }

    @Transactional(noRollbackFor = CustomException.class)
    public String verifyResetAuthCode(String email, String code) {
        AuthVerificationChallenge challenge = challengeRepository
                .findForUpdate(email, PASSWORD_RESET)
                .orElseThrow(() -> new CustomException(ErrorCode.AUTH_CODE_INVALID));

        if (challenge.isCodeExpired(Instant.now())) {
            challenge.invalidateCode();
            throw new CustomException(ErrorCode.AUTH_CODE_INVALID);
        }

        if (!matchesHash(code, challenge.getCodeHash())) {
            int attempts = challenge.recordFailedAttempt();
            if (attempts >= MAX_ATTEMPTS) {
                challenge.invalidateCode();
                throw new CustomException(ErrorCode.AUTH_CODE_ATTEMPTS_EXCEEDED);
            }
            throw new CustomException(ErrorCode.AUTH_CODE_INVALID);
        }

        String token = UUID.randomUUID().toString();
        challenge.issueResetToken(hash(token), Instant.now().plus(RESET_TOKEN_TTL));
        return token;
    }

    @Transactional
    public void register(SignupRequestDto dto) {
        if (!dto.getPassword().equals(dto.getPassWordCheck())) {
            throw new CustomException(ErrorCode.PASSWORD_CONFIRM_MISMATCH);
        }
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new CustomException(ErrorCode.EMAIL_ALREADY_EXISTS);
        }

        AuthVerificationChallenge challenge = challengeRepository
                .findForUpdate(dto.getEmail(), SIGNUP)
                .orElseThrow(() -> new CustomException(ErrorCode.EMAIL_NOT_VERIFIED));
        if (!challenge.isEmailVerified(Instant.now())) {
            throw new CustomException(ErrorCode.EMAIL_NOT_VERIFIED);
        }

        User user = new User(
                dto.getEmail(),
                passwordEncoder.encode(dto.getPassword()),
                dto.getName()
        );
        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            if (DbErrors.isDuplicateKey(e)) {
                throw new CustomException(ErrorCode.EMAIL_ALREADY_EXISTS);
            }
            throw e;
        }
        challengeRepository.delete(challenge);
    }

    @Transactional
    public String consumeResetToken(String token) {
        AuthVerificationChallenge challenge = challengeRepository
                .findByResetTokenHashForUpdate(hash(token))
                .orElseThrow(() -> new CustomException(ErrorCode.RESET_TOKEN_INVALID));

        if (challenge.isResetTokenExpired(Instant.now())) {
            challenge.consumeResetToken();
            throw new CustomException(ErrorCode.RESET_TOKEN_INVALID);
        }

        String email = challenge.getEmail();
        challenge.consumeResetToken();
        return email;
    }

    private AuthVerificationChallenge getOrCreateChallenge(String email, String purpose) {
        return challengeRepository.findForUpdate(email, purpose)
                .orElseGet(() -> challengeRepository.save(
                        new AuthVerificationChallenge(email, purpose)));
    }

    private void checkAndRecordSend(String email) {
        rateLimitRepository.createIfAbsent(email);
        AuthEmailRateLimit ignoredLock = rateLimitRepository.findForUpdate(email)
                .orElseThrow(() -> new IllegalStateException("이메일 발송 제한 정보를 만들 수 없습니다."));

        Instant now = Instant.now();
        sendLogRepository.deleteOldLogs(email, now.minus(Duration.ofDays(1)));
        if (sendLogRepository.existsByEmailAndSentAtAfter(
                email, now.minus(Duration.ofMinutes(1)))) {
            throw new CustomException(ErrorCode.AUTH_SEND_RATE_LIMITED);
        }
        if (sendLogRepository.countByEmailAndSentAtAfter(
                email, now.minus(Duration.ofDays(1))) >= MAX_DAILY_SENDS) {
            throw new CustomException(ErrorCode.AUTH_SEND_RATE_LIMITED);
        }
        sendLogRepository.save(new AuthEmailSendLog(email, now));
    }

    private String createSixDigitCode() {
        return String.format("%06d", secureRandom.nextInt(1_000_000));
    }

    private void publishMail(String email, String subject, String code) {
        eventPublisher.publishEvent(new AuthEmailRequested(
                email,
                subject,
                "인증번호는 [" + code + "] 입니다."
        ));
    }

    private String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256을 사용할 수 없습니다.", e);
        }
    }

    private boolean matchesHash(String rawValue, String storedHash) {
        if (rawValue == null || storedHash == null) {
            return false;
        }
        return MessageDigest.isEqual(
                hash(rawValue).getBytes(StandardCharsets.US_ASCII),
                storedHash.getBytes(StandardCharsets.US_ASCII)
        );
    }
}
