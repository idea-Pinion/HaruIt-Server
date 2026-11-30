
package HaruIt.domain.auth.Service;

import HaruIt.domain.auth.dto.PasswordResetRequestDto;
import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.UserRepository;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SignupService signupService;

    // 비밀번호 재설정
    @Transactional
    public void resetPassword(PasswordResetRequestDto dto) {
        // 토큰은 여기서 사용 즉시 삭제되므로 한 번만 쓸 수 있습니다.
        String email = signupService.consumeResetToken(dto.getResetToken());

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        String encodedPassword =
                passwordEncoder.encode(dto.getNewPassword());

        user.changePassword(encodedPassword);
    }
}
