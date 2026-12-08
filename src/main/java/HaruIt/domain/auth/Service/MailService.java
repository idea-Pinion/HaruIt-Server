package HaruIt.domain.auth.Service;

import HaruIt.domain.auth.event.AuthEmailRequested;
import HaruIt.global.config.AsyncConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@RequiredArgsConstructor
@Slf4j
public class MailService {
    private final JavaMailSender mailSender;

    @Async(AsyncConfig.MAIL_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void sendAfterCommit(AuthEmailRequested request) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(request.recipient());
        message.setSubject(request.subject());
        message.setText(request.body());

        try {
            mailSender.send(message);
        } catch (MailException e) {
            log.error("인증 메일 발송에 실패했습니다.", e);
        }
    }
}
