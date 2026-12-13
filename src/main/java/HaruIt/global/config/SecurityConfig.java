package HaruIt.global.config;

import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityContextRepository securityContextRepository,
            @Value("${haruit.security.allowed-origins}") String[] allowedOrigins,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver
    ) throws Exception {

        http
                .securityContext(context -> context
                        .securityContextRepository(securityContextRepository))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(WebConfig.API_PREFIX + "/auth/**").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, e) -> {
                            CustomException ex = new CustomException(ErrorCode.UNAUTHENTICATED);
                            if (exceptionResolver.resolveException(request, response, null, ex) == null) {
                                response.sendError(ErrorCode.UNAUTHENTICATED.getStatus().value());
                            }
                        }))
                // CSRF 방어 (#39): 토큰 대신 2중 방어
                // 1) 세션 쿠키 SameSite=Lax → 다른 사이트의 POST/PATCH/DELETE에 쿠키 미전송
                // 2) OriginCheckFilter → 허용되지 않은 Origin의 상태 변경 요청 거부 (형제 서브도메인 포함)
                // - 전제: GET 요청은 상태를 변경하지 않음 (Lax는 최상위 GET 이동에 쿠키를 전송)
                // - 네이티브 앱은 Origin 헤더와 브라우저 쿠키 자동 전송이 없어 CSRF 대상이 아님
                .addFilterBefore(new OriginCheckFilter(allowedOrigins, exceptionResolver), CsrfFilter.class)
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable);

        return http.build();
    }

}
