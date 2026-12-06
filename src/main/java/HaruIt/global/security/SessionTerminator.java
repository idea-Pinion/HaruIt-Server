package HaruIt.global.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SessionTerminator {
    private final FindByIndexNameSessionRepository<? extends Session> sessionRepository;

    public void logoutCurrent(HttpServletRequest request, HttpServletResponse response) {
        new SecurityContextLogoutHandler().logout(request, response,
                SecurityContextHolder.getContext().getAuthentication());
    }

    public void terminateAll(Long userId) {
        terminateAllExcept(userId, null);
    }

    public void terminateAllExcept(Long userId, String keepSessionId) {
        sessionRepository.findByPrincipalName(String.valueOf(userId)).keySet().stream()
                .filter(sessionId -> !sessionId.equals(keepSessionId))
                .forEach(sessionRepository::deleteById);
    }
}
