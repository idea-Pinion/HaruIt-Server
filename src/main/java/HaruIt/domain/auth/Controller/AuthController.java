package HaruIt.domain.auth.Controller;

import HaruIt.domain.auth.Service.LoginService;
import HaruIt.domain.auth.Service.SignupService;
import HaruIt.domain.auth.dto.EmailDto;
import HaruIt.domain.auth.dto.LoginRequestDto;
import HaruIt.domain.auth.dto.SignupRequestDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;
import HaruIt.domain.users.entity.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Map;
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final SignupService signupService;
    private final LoginService loginService;
    private final SecurityContextRepository securityContextRepository;

    // 이메일 인증번호 전송
    @PostMapping("/email/send-code")
    public ResponseEntity<String> sendEmailCode(
            @Valid @RequestBody EmailDto request) {

        if ("signup".equals(request.getPurpose())) {
            signupService.sendAuthCode(request.getEmail());
        } else if ("reset".equals(request.getPurpose())) {
            signupService.sendResetAuthCode(request.getEmail());
        } else {
            return ResponseEntity.badRequest()
                    .body("purpose 값은 signup 또는 reset이어야 합니다.");
        }

        return ResponseEntity.ok("인증번호가 발송되었습니다.");
    }

    // 이메일 인증번호 확인
    @PostMapping("/email/verify-code")
    public ResponseEntity<?> verifyEmailCode(
            @Valid @RequestBody EmailDto request) {

        if (request.getCode() == null || request.getCode().isBlank()) {
            return ResponseEntity.badRequest().body("인증번호를 입력해주세요.");
        }

        if ("reset".equals(request.getPurpose())) {
            String resetToken = signupService.verifyResetAuthCode(
                    request.getEmail(),
                    request.getCode()
            );

            return ResponseEntity.ok(Map.of("resetToken", resetToken));
        }

        if ("signup".equals(request.getPurpose())) {
            boolean verified = signupService.verifyCode(
                    request.getEmail(),
                    request.getCode()
            );

            if (verified) {
                return ResponseEntity.ok("인증이 완료되었습니다.");
            }
        }

        return ResponseEntity.badRequest()
                .body("인증번호가 일치하지 않거나 만료되었습니다.");
    }

    // 회원가입
    @PostMapping("/signup")
    public ResponseEntity<String> signup(
            @Valid @RequestBody SignupRequestDto signupRequestDto) {

        signupService.register(signupRequestDto);

        return ResponseEntity.ok("회원가입이 성공적으로 완료되었습니다.");
    }

    // 로그인
    // 로그인
    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequestDto loginRequestDto,
            HttpServletRequest request,
            HttpServletResponse response) {

        User user = loginService.login(
                loginRequestDto.getEmail(),
                loginRequestDto.getPassword()
        );

        if (user == null) {
            return ResponseEntity.status(401)
                    .body("이메일 또는 비밀번호가 틀렸습니다.");
        }

        var authentication = new UsernamePasswordAuthenticationToken(
                user.getEmail(),
                null,
                java.util.List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        securityContextRepository.saveContext(context, request, response);

        return ResponseEntity.ok(
                new HaruIt.domain.auth.dto.LoginResponseDto(
                        user.getEmail(),
                        user.getNickname(),
                        "로그인에 성공했습니다."
                )
        );
    }

    // 로그아웃
    @PostMapping("/logout")
    public ResponseEntity<String> logout(
            HttpServletRequest request,
            HttpServletResponse response) {

        SecurityContextHolder.clearContext();

        if (request.getSession(false) != null) {
            request.getSession(false).invalidate();
        }

        return ResponseEntity.ok("로그아웃되었습니다.");
    }

}