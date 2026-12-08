package HaruIt.domain.users.service;

import HaruIt.domain.users.repository.UserRepository;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class UserLock {
    private final UserRepository userRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public void acquire(Long userId) {
        userRepository.lockById(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
    }
}
