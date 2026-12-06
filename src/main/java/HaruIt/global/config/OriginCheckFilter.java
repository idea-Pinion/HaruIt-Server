package HaruIt.global.config;

import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.io.IOException;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

public class OriginCheckFilter extends OncePerRequestFilter {

    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");

    private final Set<String> allowedOrigins;
    private final HandlerExceptionResolver exceptionResolver;

    public OriginCheckFilter(String[] allowedOrigins, HandlerExceptionResolver exceptionResolver) {
        this.exceptionResolver = exceptionResolver;
        this.allowedOrigins = Arrays.stream(allowedOrigins)
                .map(String::trim)
                .map(o -> o.endsWith("/") ? o.substring(0, o.length() - 1) : o)
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String origin = request.getHeader("Origin");
        if (!SAFE_METHODS.contains(request.getMethod()) && origin != null && !allowedOrigins.contains(origin)) {
            CustomException ex = new CustomException(ErrorCode.FORBIDDEN_ORIGIN,
                    "허용되지 않은 출처의 요청입니다: " + origin);
            if (exceptionResolver.resolveException(request, response, null, ex) == null) {
                response.sendError(ErrorCode.FORBIDDEN_ORIGIN.getStatus().value());
            }
            return;
        }
        chain.doFilter(request, response);
    }
}
