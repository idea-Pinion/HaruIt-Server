package HaruIt.domain.auth.service;

import HaruIt.domain.auth.event.AuthEmailRequested;
import HaruIt.global.config.AsyncConfig;
import HaruIt.global.mail.EmailSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@RequiredArgsConstructor
@Slf4j
public class MailService {
    private final EmailSender emailSender;

    @Async(AsyncConfig.MAIL_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void sendAfterCommit(AuthEmailRequested request) {
        try {
            emailSender.send(request.recipient(), request.subject(), request.body());
        } catch (RuntimeException e) {
            // SMTP(MailException)와 SES(SdkException) 실패를 같은 메시지로 남긴다 → 로그 검색어 하나로 찾기
            log.error("인증 메일 발송에 실패했습니다.", e);
        }
    }
}
