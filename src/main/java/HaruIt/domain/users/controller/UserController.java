package HaruIt.domain.users.controller;

import HaruIt.domain.report.dto.LifetimeSummaryResponse;
import HaruIt.domain.report.service.ReportService;
import HaruIt.domain.users.dto.DeviceRegisterRequest;
import HaruIt.domain.users.dto.DeviceUnregisterRequest;
import HaruIt.domain.users.dto.NotificationSettingDto;
import HaruIt.domain.users.dto.PasswordChangeRequest;
import HaruIt.domain.users.dto.ProfileResponse;
import HaruIt.domain.users.dto.ProfileUpdateRequest;
import HaruIt.domain.users.dto.SleepSettingDto;
import HaruIt.domain.users.service.UserService;
import HaruIt.global.security.SessionTerminator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users/me")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;
    private final SessionTerminator sessionTerminator;
    private final ReportService reportService;

    @GetMapping
    public ProfileResponse getProfile(@AuthenticationPrincipal Long userId) {
        return userService.getProfile(userId);
    }

    @GetMapping("/summary")
    public LifetimeSummaryResponse getSummary(@AuthenticationPrincipal Long userId) {
        return reportService.getLifetime(userId);
    }

    @PatchMapping
    public ProfileResponse updateProfile(@AuthenticationPrincipal Long userId,
                                         @RequestBody @Valid ProfileUpdateRequest req) {
        return userService.updateProfile(userId, req);
    }

    @PatchMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal Long userId,
                               @RequestBody @Valid PasswordChangeRequest req,
                               HttpServletRequest request) {
        userService.changePassword(userId, req);
        HttpSession current = request.getSession(false);
        sessionTerminator.terminateAllExcept(userId, current == null ? null : current.getId());
        if (current != null) request.changeSessionId();
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void withdraw(@AuthenticationPrincipal Long userId,
                         HttpServletRequest request,
                         HttpServletResponse response) {
        userService.withdraw(userId);
        // 세션이 남아 있으면 같은 쿠키로 기록 API가 계속 동작해 삭제된 userId로 데이터가 다시 생긴다
        // 탈퇴 트랜잭션이 커밋된 뒤에만 실행된다 (withdraw()에서 예외가 나면 세션은 유지)
        sessionTerminator.terminateAll(userId);
        sessionTerminator.logoutCurrent(request, response);
    }

    @GetMapping("/settings/sleep")
    public SleepSettingDto getSleepSetting(@AuthenticationPrincipal Long userId) {
        return userService.getSleepSetting(userId);
    }

    @PatchMapping("/settings/sleep")
    public SleepSettingDto updateSleepSetting(@AuthenticationPrincipal Long userId,
                                              @RequestBody @Valid SleepSettingDto req) {
        return userService.updateSleepSetting(userId, req);
    }

    @GetMapping("/settings/notification")
    public NotificationSettingDto getNotificationSetting(@AuthenticationPrincipal Long userId) {
        return userService.getNotificationSetting(userId);
    }

    @PatchMapping("/settings/notification")
    public NotificationSettingDto updateNotificationSetting(@AuthenticationPrincipal Long userId,
                                                            @RequestBody @Valid NotificationSettingDto req) {
        return userService.updateNotificationSetting(userId, req);
    }

    @PostMapping("/devices")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void registerDevice(@AuthenticationPrincipal Long userId,
                               @RequestBody @Valid DeviceRegisterRequest req) {
        userService.registerDevice(userId, req);
    }

    @DeleteMapping("/devices")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unregisterDevice(@AuthenticationPrincipal Long userId,
                                 @RequestBody @Valid DeviceUnregisterRequest req) {
        userService.unregisterDevice(userId, req.token());
    }
}
