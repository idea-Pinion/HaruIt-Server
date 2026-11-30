package HaruIt.domain.auth.Service;

import HaruIt.domain.auth.dto.SignupRequestDto;
import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class SignupService {

    private static final int MAX_ATTEMPTS = 5;
    private static final Duration CODE_TTL = Duration.ofMinutes(5);
    private static final Duration RESET_TOKEN_TTL = Duration.ofMinutes(10);

    private final UserRepository userRepository;
    private final JavaMailSender mailSender;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom = new SecureRandom();

    // 이메일 인증 코드와 재설정 인증 코드를 분리해 보관합니다.
    private final ConcurrentMap<String, CodeState> signupCodes =
            new ConcurrentHashMap<>();
    private final ConcurrentMap<String, CodeState> resetCodes =
            new ConcurrentHashMap<>();

    // 회원가입 이메일 인증 완료 기록
    private final ConcurrentMap<String, Instant> verifiedEmails =
            new ConcurrentHashMap<>();

    // 비밀번호 재설정 토큰
    private final ConcurrentMap<String, ResetToken> resetTokens =
            new ConcurrentHashMap<>();

    // 이메일별 발송 시각 기록
    private final ConcurrentMap<String, List<Instant>> sendHistory =
            new ConcurrentHashMap<>();

    private record CodeState(String code, Instant expiresAt, int attempts) {}
    private record ResetToken(String email, Instant expiresAt) {}

    public SignupService(
            UserRepository userRepository,
            JavaMailSender mailSender,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.mailSender = mailSender;
        this.passwordEncoder = passwordEncoder;
    }

    public boolean isEmailDuplicate(String email) {
        return userRepository.findByEmail(email).isPresent();
    }

    // 회원가입 인증번호 전송
    public void sendAuthCode(String email) {
        if (isEmailDuplicate(email)) {
            throw new IllegalArgumentException("이미 가입된 이메일입니다.");
        }

        checkAndRecordSend(email);

        String code = createSixDigitCode();
        signupCodes.put(
                email,
                new CodeState(code, Instant.now().plus(CODE_TTL), 0)
        );
        verifiedEmails.remove(email);

        sendMail(email, "이음(EUM) 이메일 인증번호", code);
    }

    // 회원가입 인증번호 확인
    public boolean verifyCode(String email, String code) {
        CodeState saved = signupCodes.get(email);

        if (saved == null || Instant.now().isAfter(saved.expiresAt())) {
            signupCodes.remove(email);
            return false;
        }

        if (!saved.code().equals(code)) {
            int nextAttempts = saved.attempts() + 1;

            if (nextAttempts >= MAX_ATTEMPTS) {
                signupCodes.remove(email, saved);
            } else {
                signupCodes.replace(
                        email,
                        saved,
                        new CodeState(saved.code(), saved.expiresAt(), nextAttempts)
                );
            }
            return false;
        }

        verifiedEmails.put(email, saved.expiresAt());
        signupCodes.remove(email, saved);
        return true;
    }

    // 비밀번호 재설정 인증번호 전송
    public void sendResetAuthCode(String email) {
        if (!isEmailDuplicate(email)) {
            throw new IllegalArgumentException("가입된 이메일이 아닙니다.");
        }

        checkAndRecordSend(email);

        String code = createSixDigitCode();
        resetCodes.put(
                email,
                new CodeState(code, Instant.now().plus(CODE_TTL), 0)
        );

        sendMail(email, "이음(EUM) 비밀번호 재설정 인증번호", code);
    }

    // 재설정 인증번호 확인 후 일회용 토큰 발급
    public String verifyResetAuthCode(String email, String code) {
        CodeState saved = resetCodes.get(email);

        if (saved == null || Instant.now().isAfter(saved.expiresAt())) {
            resetCodes.remove(email);
            throw new IllegalArgumentException("인증번호가 없거나 만료되었습니다.");
        }

        if (!saved.code().equals(code)) {
            int nextAttempts = saved.attempts() + 1;

            if (nextAttempts >= MAX_ATTEMPTS) {
                resetCodes.remove(email, saved);
                throw new IllegalArgumentException("인증번호 입력 횟수를 초과했습니다.");
            }

            resetCodes.replace(
                    email,
                    saved,
                    new CodeState(saved.code(), saved.expiresAt(), nextAttempts)
            );
            throw new IllegalArgumentException("인증번호가 올바르지 않습니다.");
        }

        resetCodes.remove(email, saved);

        String token = UUID.randomUUID().toString();
        resetTokens.put(
                token,
                new ResetToken(email, Instant.now().plus(RESET_TOKEN_TTL))
        );

        return token;
    }

    // 회원가입
    @Transactional
    public void register(SignupRequestDto dto) {
        if (!dto.getPassword().equals(dto.getPassWordCheck())) {
            throw new IllegalArgumentException("비밀번호가 일치하지 않습니다.");
        }

        if (isEmailDuplicate(dto.getEmail())) {
            throw new IllegalArgumentException("이미 가입된 이메일입니다.");
        }

        Instant verifiedUntil = verifiedEmails.get(dto.getEmail());

        if (verifiedUntil == null || Instant.now().isAfter(verifiedUntil)) {
            verifiedEmails.remove(dto.getEmail());
            throw new IllegalArgumentException("이메일 인증을 먼저 완료해주세요.");
        }

        String encodedPassword = passwordEncoder.encode(dto.getPassword());
        User user = new User(dto.getEmail(), encodedPassword, dto.getName());

        userRepository.save(user);
        verifiedEmails.remove(dto.getEmail());
    }

    // 토큰을 한 번 사용하고 이메일 반환
    public String consumeResetToken(String token) {
        ResetToken saved = resetTokens.remove(token);

        if (saved == null || Instant.now().isAfter(saved.expiresAt())) {
            throw new IllegalArgumentException("유효하지 않거나 만료된 재설정 토큰입니다.");
        }

        return saved.email();
    }

    private String createSixDigitCode() {
        return String.format("%06d", secureRandom.nextInt(1_000_000));
    }

    private void sendMail(String email, String subject, String code) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject(subject);
        message.setText("인증번호는 [" + code + "] 입니다.");
        mailSender.send(message);
    }

    // 같은 이메일은 1분에 1회, 하루 5회까지만 발송
    private synchronized void checkAndRecordSend(String email) {
        Instant now = Instant.now();
        List<Instant> recent = sendHistory.getOrDefault(email, new ArrayList<>());

        recent.removeIf(time -> time.isBefore(now.minus(Duration.ofDays(1))));

        boolean sentWithinOneMinute = recent.stream()
                .anyMatch(time -> time.isAfter(now.minus(Duration.ofMinutes(1))));

        if (sentWithinOneMinute) {
            throw new IllegalArgumentException("인증번호는 1분 후 다시 요청해주세요.");
        }

        if (recent.size() >= 5) {
            throw new IllegalArgumentException("하루 인증번호 발송 횟수를 초과했습니다.");
        }

        recent.add(now);
        sendHistory.put(email, recent);
    }
}