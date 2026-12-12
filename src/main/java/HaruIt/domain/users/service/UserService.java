package HaruIt.domain.users.service;

import HaruIt.domain.users.dto.PasswordChangeRequest;
import HaruIt.domain.users.dto.ProfileResponse;
import HaruIt.domain.users.dto.ProfileUpdateRequest;
import HaruIt.domain.users.dto.SleepSettingDto;
import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.event.UserWithdrawnEvent;
import HaruIt.domain.users.repository.UserRepository;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
@Transactional
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher eventPublisher;
    private final UserLock userLock;

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(Long userId) {
        return ProfileResponse.from(getUser(userId));
    }

    public ProfileResponse updateProfile(Long userId, ProfileUpdateRequest req) {
        User user = getUser(userId);
        user.updateNickname(req.nickname());
        user.updateWeight(req.weightKg());
        return ProfileResponse.from(user);
    }

    public void clearWeight(Long userId) {
        getUser(userId).clearWeight();
    }

    public void changePassword(Long userId, PasswordChangeRequest req) {
        User user = getUser(userId);
        if (!passwordEncoder.matches(req.currentPassword(), user.getPassword()))
            throw new CustomException(ErrorCode.PASSWORD_MISMATCH);
        if (req.currentPassword().equals(req.newPassword()))
            throw new CustomException(ErrorCode.SAME_PASSWORD);
        user.changePassword(passwordEncoder.encode(req.newPassword()));
    }

    public void withdraw(Long userId) {
        // 기록 작성과 같은 순서(users 행 → 기록 테이블)로 잠가 교착 상태와 고아 데이터를 막는다
        userLock.acquire(userId);
        User user = getUser(userId);
        // 동기 리스너 → 같은 트랜잭션에서 records/targets/timer/auth 데이터 삭제 (실패 시 탈퇴 전체 롤백)
        eventPublisher.publishEvent(new UserWithdrawnEvent(userId, user.getEmail()));
        userRepository.delete(user);
    }

    @Transactional(readOnly = true)
    public SleepSettingDto getSleepSetting(Long userId) {
        return SleepSettingDto.from(getUser(userId).getSleepSetting());
    }

    public SleepSettingDto updateSleepSetting(Long userId, SleepSettingDto req) {
        var setting = getUser(userId).getSleepSetting();
        setting.update(req.targetBedTime(), req.targetWakeTime());
        return SleepSettingDto.from(setting);
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
    }
}
