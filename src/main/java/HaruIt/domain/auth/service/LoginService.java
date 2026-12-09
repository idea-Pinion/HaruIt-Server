package HaruIt.domain.auth.service;

import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.UserRepository;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class LoginService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptService loginAttemptService;

    private final String dummyPasswordHash;

    public LoginService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            LoginAttemptService loginAttemptService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.loginAttemptService = loginAttemptService;
        this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    public User login(String email, String password) {
        loginAttemptService.checkNotLocked(email);
        loginAttemptService.recordAttempt(email);
        loginAttemptService.checkNotLocked(email);

        User user = userRepository.findByEmail(email).orElse(null);
        String passwordHash = (user != null) ? user.getPassword() : dummyPasswordHash;
        boolean matches = passwordEncoder.matches(password, passwordHash);

        if (user == null || !matches) {
            throw new CustomException(ErrorCode.LOGIN_FAILED);
        }

        loginAttemptService.reset(email);
        return user;
    }
}
