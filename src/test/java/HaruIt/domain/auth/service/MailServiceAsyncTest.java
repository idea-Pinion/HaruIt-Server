package HaruIt.domain.auth.service;

import HaruIt.domain.auth.event.AuthEmailRequested;
import HaruIt.global.config.AsyncConfig;
import HaruIt.global.mail.EmailSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

@SpringJUnitConfig({AsyncConfig.class, MailService.class, MailServiceAsyncTest.EmailSenderConfig.class})
class MailServiceAsyncTest {
    private static final AuthEmailRequested REQUEST =
            new AuthEmailRequested("user@haruit.test", "하루잇(HaruIt) 이메일 인증번호", "인증번호는 [123456] 입니다.");

    @Autowired private MailService mailService;
    @Autowired private EmailSender emailSender;

    @BeforeEach
    void setUp() {
        reset(emailSender);
    }

    @Test
    void 메일은_요청_스레드가_아닌_메일_전용_스레드에서_보낸다() throws Exception {
        AtomicReference<String> sentOn = new AtomicReference<>();
        CountDownLatch sent = new CountDownLatch(1);
        doAnswer(inv -> {
            sentOn.set(Thread.currentThread().getName());
            sent.countDown();
            return null;
        }).when(emailSender).send(anyString(), anyString(), anyString());

        mailService.sendAfterCommit(REQUEST);

        assertThat(sent.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(sentOn.get())
                .startsWith("mail-")
                .isNotEqualTo(Thread.currentThread().getName());
    }

    @Test
    void 메일_서버가_느려도_호출한_쪽은_기다리지_않는다() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        doAnswer(inv -> {
            release.await(5, TimeUnit.SECONDS);   // 느린 메일 서버 흉내
            return null;
        }).when(emailSender).send(anyString(), anyString(), anyString());

        long start = System.nanoTime();
        mailService.sendAfterCommit(REQUEST);
        Duration elapsed = Duration.ofNanos(System.nanoTime() - start);
        release.countDown();

        assertThat(elapsed).isLessThan(Duration.ofSeconds(1));
    }

    @Test
    void 요청의_받는_사람_제목_본문을_그대로_넘긴다() {
        mailService.sendAfterCommit(REQUEST);

        verify(emailSender, timeout(5000)).send(REQUEST.recipient(), REQUEST.subject(), REQUEST.body());
    }

    @Configuration
    static class EmailSenderConfig {
        @Bean
        EmailSender emailSender() {
            return mock(EmailSender.class);
        }
    }
}
