package HaruIt.global.mail;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class SmtpEmailSenderTest {
    private final JavaMailSender mailSender = mock(JavaMailSender.class);

    @Test
    void 받는_사람_제목_본문을_채워_보낸다() {
        new SmtpEmailSender(mailSender, "").send("user@haruit.test", "제목", "본문");

        SimpleMailMessage sent = captureSent();
        assertThat(sent.getTo()).containsExactly("user@haruit.test");
        assertThat(sent.getSubject()).isEqualTo("제목");
        assertThat(sent.getText()).isEqualTo("본문");
    }

    @Test
    void 보내는_주소를_비워_두면_From을_지정하지_않는다() {
        new SmtpEmailSender(mailSender, "").send("user@haruit.test", "제목", "본문");

        assertThat(captureSent().getFrom()).isNull();
    }

    @Test
    void 보내는_주소가_있으면_From으로_쓴다() {
        new SmtpEmailSender(mailSender, "noreply@haruit.test").send("user@haruit.test", "제목", "본문");

        assertThat(captureSent().getFrom()).isEqualTo("noreply@haruit.test");
    }

    private SimpleMailMessage captureSent() {
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        return captor.getValue();
    }
}
