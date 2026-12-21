package HaruIt.global.mail;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sesv2.SesV2Client;
import software.amazon.awssdk.services.sesv2.model.Body;
import software.amazon.awssdk.services.sesv2.model.Content;
import software.amazon.awssdk.services.sesv2.model.Destination;
import software.amazon.awssdk.services.sesv2.model.EmailContent;
import software.amazon.awssdk.services.sesv2.model.Message;
import software.amazon.awssdk.services.sesv2.model.SendEmailRequest;

import java.nio.charset.StandardCharsets;

@Component
@ConditionalOnProperty(prefix = "haruit.mail", name = "provider", havingValue = "ses")
public class SesEmailSender implements EmailSender {
    private static final String CHARSET = StandardCharsets.UTF_8.name();

    private final SesV2Client client;
    private final String from;

    public SesEmailSender(SesV2Client client,
                          @Value("${haruit.mail.from:}") String from) {
        // SES는 인증된 주소로만 보낼 수 있으므로 비어 있으면 서버를 띄우지 않는다
        if (from.isBlank())
            throw new IllegalStateException("haruit.mail.provider=ses이면 haruit.mail.from(MAIL_FROM)이 필요합니다.");
        this.client = client;
        this.from = from;
    }

    @Override
    public void send(String to, String subject, String body) {
        SendEmailRequest request = SendEmailRequest.builder()
                .fromEmailAddress(from)
                .destination(Destination.builder().toAddresses(to).build())
                .content(EmailContent.builder()
                        .simple(Message.builder()
                                .subject(utf8(subject))
                                .body(Body.builder().text(utf8(body)).build())
                                .build())
                        .build())
                .build();
        client.sendEmail(request);
    }

    private static Content utf8(String data) {
        return Content.builder().data(data).charset(CHARSET).build();
    }
}
