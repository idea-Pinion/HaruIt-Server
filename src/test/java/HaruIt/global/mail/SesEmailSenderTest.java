package HaruIt.global.mail;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.sesv2.SesV2Client;
import software.amazon.awssdk.services.sesv2.model.SendEmailRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class SesEmailSenderTest {
    private final SesV2Client client = mock(SesV2Client.class);

    @Test
    void 보내는_주소_받는_사람_제목_본문을_UTF8로_채워_보낸다() {
        new SesEmailSender(client, "noreply@haruit.test")
                .send("user@haruit.test", "하루잇(HaruIt) 이메일 인증번호", "인증번호는 [123456] 입니다.");

        ArgumentCaptor<SendEmailRequest> captor = ArgumentCaptor.forClass(SendEmailRequest.class);
        verify(client).sendEmail(captor.capture());
        SendEmailRequest sent = captor.getValue();

        assertThat(sent.fromEmailAddress()).isEqualTo("noreply@haruit.test");
        assertThat(sent.destination().toAddresses()).containsExactly("user@haruit.test");
        assertThat(sent.content().simple().subject().data()).isEqualTo("하루잇(HaruIt) 이메일 인증번호");
        assertThat(sent.content().simple().subject().charset()).isEqualTo("UTF-8");
        assertThat(sent.content().simple().body().text().data()).isEqualTo("인증번호는 [123456] 입니다.");
        assertThat(sent.content().simple().body().text().charset()).isEqualTo("UTF-8");
    }

    @Test
    void 보내는_주소가_없으면_서버를_띄우지_않는다() {
        assertThatThrownBy(() -> new SesEmailSender(client, " "))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("MAIL_FROM");
    }
}
