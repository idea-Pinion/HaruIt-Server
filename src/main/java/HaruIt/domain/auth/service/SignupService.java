package HaruIt.domain.auth.service;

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
import lombok.extern.slf4j.Slf4j;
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

@Slf4j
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
                .orElseThrow(() -> verifyFailure(SIGNUP, email, "NO_CHALLENGE", 0, ErrorCode.AUTH_CODE_NOT_ISSUED));

        Instant now = Instant.now();
        // 이미 인증된 상태에서 온 중복 요청(버튼 연타, 재시도)은 성공으로 처리한다.
        // 아래 만료 분기로 내려가면 codeHash가 null이라 invalidateCode()가 인증 상태를 지워버린다.
        if (challenge.isEmailVerified(now)) {
            return;
        }

        // 회원가입은 이메일 중복 여부가 이미 공개되므로 실패 사유를 나눠 알려준다.
        // 비밀번호 재설정(verifyResetAuthCode)은 계정 존재 여부가 드러나지 않도록 A002 하나로 유지한다.
        if (!challenge.hasIssuedCode()) {
            throw verifyFailure(SIGNUP, email, "NO_CODE", challenge.getAttempts(), ErrorCode.AUTH_CODE_NOT_ISSUED);
        }

        if (challenge.isCodeExpired(now)) {
            challenge.invalidateCode();
            throw verifyFailure(SIGNUP, email, "EXPIRED", 0, ErrorCode.AUTH_CODE_EXPIRED);
        }

        if (!matchesHash(code, challenge.getCodeHash())) {
            int attempts = challenge.recordFailedAttempt();
            if (attempts >= MAX_ATTEMPTS) {
                challenge.invalidateCode();
                throw verifyFailure(SIGNUP, email, "ATTEMPTS_EXCEEDED", attempts, ErrorCode.AUTH_CODE_ATTEMPTS_EXCEEDED);
            }
            throw verifyFailure(SIGNUP, email, "MISMATCH", attempts, ErrorCode.AUTH_CODE_INVALID);
        }

        challenge.markEmailVerified(now.plus(CODE_TTL));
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
                .orElseThrow(() -> verifyFailure(PASSWORD_RESET, email, "NO_CHALLENGE", 0, ErrorCode.AUTH_CODE_INVALID));

        // 응답은 A002 하나로 유지하고(계정 존재 여부 비노출), 실제 사유는 서버 로그에만 남긴다.
        if (challenge.isCodeExpired(Instant.now())) {
            String reason = challenge.hasIssuedCode() ? "EXPIRED" : "NO_CODE";
            challenge.invalidateCode();
            throw verifyFailure(PASSWORD_RESET, email, reason, 0, ErrorCode.AUTH_CODE_INVALID);
        }

        if (!matchesHash(code, challenge.getCodeHash())) {
            int attempts = challenge.recordFailedAttempt();
            if (attempts >= MAX_ATTEMPTS) {
                challenge.invalidateCode();
                throw verifyFailure(PASSWORD_RESET, email, "ATTEMPTS_EXCEEDED", attempts, ErrorCode.AUTH_CODE_ATTEMPTS_EXCEEDED);
            }
            throw verifyFailure(PASSWORD_RESET, email, "MISMATCH", attempts, ErrorCode.AUTH_CODE_INVALID);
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

    /** 인증번호 확인 실패 사유를 로그로 남기고 응답용 예외를 돌려준다. 운영 DB를 직접 조회하지 않고도 원인을 찾기 위함 */
    private CustomException verifyFailure(
            String purpose, String email, String reason, int attempts, ErrorCode errorCode) {
        log.info("[auth-verify] 인증번호 확인 실패 purpose={} email={} reason={} attempts={} code={}",
                purpose, maskEmail(email), reason, attempts, errorCode.getCode());
        return new CustomException(errorCode);
    }

    static String maskEmail(String email) {
        if (email == null) {
            return null;
        }
        int at = email.indexOf('@');
        if (at <= 0) {
            return "***";
        }
        String local = email.substring(0, at);
        String visible = local.substring(0, Math.min(2, local.length()));
        return visible + "***" + email.substring(at);
    }

    private String createSixDigitCode() {
        return String.format("%06d", secureRandom.nextInt(1_000_000));
    }

    private void publishMail(String email, String subject, String code) {
        eventPublisher.publishEvent(new AuthEmailRequested(
                email,
                subject,
                mailBody(code)
        ));
    }

    static String mailBody(String code) {
        return "인증번호는 [" + code + "] 입니다.\n\n"
                + "인증번호는 " + CODE_TTL.toMinutes() + "분 동안 유효합니다.\n"
                + "인증번호를 다시 받으면 이전 번호는 사용할 수 없으니, 가장 최근에 받은 메일의 번호를 입력해주세요.";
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
