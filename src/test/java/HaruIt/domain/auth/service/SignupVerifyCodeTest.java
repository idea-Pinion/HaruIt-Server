package HaruIt.domain.auth.service;

import HaruIt.domain.auth.entity.AuthVerificationChallenge;
import HaruIt.domain.auth.repository.AuthEmailRateLimitRepository;
import HaruIt.domain.auth.repository.AuthEmailSendLogRepository;
import HaruIt.domain.auth.repository.AuthVerificationChallengeRepository;
import HaruIt.domain.users.repository.UserRepository;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SignupVerifyCodeTest {
    private static final String EMAIL = "user@haruit.test";
    private static final String CODE = "123456";
    private static final String WRONG_CODE = "000000";

    private AuthVerificationChallengeRepository challengeRepository;
    private SignupService signupService;

    @BeforeEach
    void setUp() {
        challengeRepository = mock(AuthVerificationChallengeRepository.class);
        signupService = new SignupService(
                mock(UserRepository.class),
                challengeRepository,
                mock(AuthEmailSendLogRepository.class),
                mock(AuthEmailRateLimitRepository.class),
                mock(ApplicationEventPublisher.class),
                mock(PasswordEncoder.class)
        );
    }

    @Test
    void 인증_성공_후_같은_요청이_다시_와도_인증_상태가_유지된다() {
        AuthVerificationChallenge challenge = issued("SIGNUP", Instant.now().plus(Duration.ofMinutes(5)));

        signupService.verifyCode(EMAIL, CODE);
        signupService.verifyCode(EMAIL, CODE);

        assertThat(challenge.isEmailVerified(Instant.now())).isTrue();
    }

    @Test
    void 만료된_회원가입_인증번호는_A010을_던지고_코드를_무효화한다() {
        AuthVerificationChallenge challenge = issued("SIGNUP", Instant.now().minusSeconds(1));

        assertErrorCode(() -> signupService.verifyCode(EMAIL, CODE), ErrorCode.AUTH_CODE_EXPIRED);
        assertThat(challenge.hasIssuedCode()).isFalse();
    }

    @Test
    void 인증번호를_받은_적_없으면_A011을_던진다() {
        when(challengeRepository.findForUpdate(EMAIL, "SIGNUP")).thenReturn(Optional.empty());

        assertErrorCode(() -> signupService.verifyCode(EMAIL, CODE), ErrorCode.AUTH_CODE_NOT_ISSUED);
    }

    @Test
    void 틀린_번호는_A002_다섯_번째는_A003_그_뒤로는_A011을_던진다() {
        issued("SIGNUP", Instant.now().plus(Duration.ofMinutes(5)));

        for (int i = 1; i < 5; i++) {
            assertErrorCode(() -> signupService.verifyCode(EMAIL, WRONG_CODE), ErrorCode.AUTH_CODE_INVALID);
        }
        assertErrorCode(() -> signupService.verifyCode(EMAIL, WRONG_CODE), ErrorCode.AUTH_CODE_ATTEMPTS_EXCEEDED);
        assertErrorCode(() -> signupService.verifyCode(EMAIL, CODE), ErrorCode.AUTH_CODE_NOT_ISSUED);
    }

    @Test
    void 비밀번호_재설정은_만료돼도_계정_존재_여부를_숨기도록_A002를_던진다() {
        issued("PASSWORD_RESET", Instant.now().minusSeconds(1));

        assertErrorCode(() -> signupService.verifyResetAuthCode(EMAIL, CODE), ErrorCode.AUTH_CODE_INVALID);
    }

    @Test
    void 로그용_이메일은_앞_두_글자만_남기고_가린다() {
        assertThat(SignupService.maskEmail("s26072@gsm.hs.kr")).isEqualTo("s2***@gsm.hs.kr");
        assertThat(SignupService.maskEmail("a@haruit.test")).isEqualTo("a***@haruit.test");
        assertThat(SignupService.maskEmail("invalid")).isEqualTo("***");
    }

    @Test
    void 인증_메일_본문에_유효_시간과_최신_메일_안내가_들어간다() {
        String body = SignupService.mailBody(CODE);

        assertThat(body).contains("[123456]", "5분", "가장 최근에 받은 메일");
    }

    private AuthVerificationChallenge issued(String purpose, Instant expiresAt) {
        AuthVerificationChallenge challenge = new AuthVerificationChallenge(EMAIL, purpose);
        challenge.issueCode(sha256(CODE), expiresAt);
        when(challengeRepository.findForUpdate(EMAIL, purpose)).thenReturn(Optional.of(challenge));
        return challenge;
    }

    private static void assertErrorCode(Runnable call, ErrorCode expected) {
        assertThatThrownBy(call::run)
                .isInstanceOfSatisfying(CustomException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(expected));
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
