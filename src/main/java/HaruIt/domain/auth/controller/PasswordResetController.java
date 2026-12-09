package HaruIt.domain.auth.controller;

import HaruIt.domain.auth.service.PasswordResetService;
import HaruIt.domain.auth.dto.PasswordResetRequestDto;
import HaruIt.global.security.SessionTerminator;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth/password")
@RequiredArgsConstructor
public class PasswordResetController {

    private final PasswordResetService passwordResetService;
    private final SessionTerminator sessionTerminator;

    // 비밀번호 재설정
    @PostMapping("/reset")
    public ResponseEntity<String> resetPassword(
            @Valid @RequestBody PasswordResetRequestDto dto) {

        Long userId = passwordResetService.resetPassword(dto);
        sessionTerminator.terminateAll(userId);

        return ResponseEntity.ok("비밀번호가 변경되었습니다.");
    }
}
