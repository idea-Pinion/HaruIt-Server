package HaruIt.domain.auth.service;

import HaruIt.domain.auth.service.LoginAttemptService;
import HaruIt.domain.auth.service.LoginService;
import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.UserRepository;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LoginServiceTest {
    private static final String DUMMY_HASH = "dummy-hash";

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private LoginAttemptService attemptService;
    private LoginService loginService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        attemptService = mock(LoginAttemptService.class);
        when(passwordEncoder.encode(anyString())).thenReturn(DUMMY_HASH);
        loginService = new LoginService(userRepository, passwordEncoder, attemptService);
    }

    @Test
    void 없는_이메일도_더미_해시로_비밀번호_비교를_수행한다() {
        when(userRepository.findByEmail("none@haruit.test")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> loginService.login("none@haruit.test", "password1234"))
                .isInstanceOfSatisfying(CustomException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.LOGIN_FAILED));
        verify(passwordEncoder).matches("password1234", DUMMY_HASH);
        verify(attemptService).recordAttempt("none@haruit.test");
    }

    @Test
    void 잠긴_이메일은_사용자_조회와_비밀번호_비교_없이_거절한다() {
        org.mockito.Mockito.doThrow(new CustomException(ErrorCode.LOGIN_LOCKED))
                .when(attemptService).checkNotLocked("locked@haruit.test");

        assertThatThrownBy(() -> loginService.login("locked@haruit.test", "password1234"))
                .isInstanceOfSatisfying(CustomException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.LOGIN_LOCKED));
        verify(userRepository, never()).findByEmail(anyString());
        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }

    @Test
    void 로그인에_성공하면_실패_기록을_지운다() {
        User user = new User("me@haruit.test", "real-hash", "나");
        when(userRepository.findByEmail("me@haruit.test")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password1234", "real-hash")).thenReturn(true);

        assertThat(loginService.login("me@haruit.test", "password1234")).isSameAs(user);
        verify(attemptService).recordAttempt("me@haruit.test");  // 추가 권장: 성공해도 먼저 집계됨
        verify(attemptService).reset("me@haruit.test");
    }
}
