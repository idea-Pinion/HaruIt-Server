package HaruIt.domain.auth.event;

public record AuthEmailRequested(String recipient, String subject, String body) {
}
