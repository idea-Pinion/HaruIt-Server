package HaruIt.domain.auth.service;

import HaruIt.domain.auth.Service.MailService;
import HaruIt.domain.auth.event.AuthEmailRequested;
import HaruIt.global.config.AsyncConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;

@SpringJUnitConfig({AsyncConfig.class, MailService.class, MailServiceAsyncTest.MailSenderConfig.class})
class MailServiceAsyncTest {
    private static final AuthEmailRequested REQUEST =
            new AuthEmailRequested("user@haruit.test", "하루잇(HaruIt) 이메일 인증번호", "인증번호는 [123456] 입니다.");

    @Autowired private MailService mailService;
    @Autowired private JavaMailSender mailSender;

    @BeforeEach
    void setUp() {
        reset(mailSender);
    }

    @Test
    void 메일은_요청_스레드가_아닌_메일_전용_스레드에서_보낸다() throws Exception {
        AtomicReference<String> sentOn = new AtomicReference<>();
        CountDownLatch sent = new CountDownLatch(1);
        doAnswer(inv -> {
            sentOn.set(Thread.currentThread().getName());
            sent.countDown();
            return null;
        }).when(mailSender).send(any(SimpleMailMessage.class));

        mailService.sendAfterCommit(REQUEST);

        assertThat(sent.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(sentOn.get())
                .startsWith("mail-")
                .isNotEqualTo(Thread.currentThread().getName());
    }

    @Test
    void SMTP가_느려도_호출한_쪽은_기다리지_않는다() throws Exception {
        CountDownLatch smtpRelease = new CountDownLatch(1);
        doAnswer(inv -> {
            smtpRelease.await(5, TimeUnit.SECONDS);   // 느린 SMTP 서버 흉내
            return null;
        }).when(mailSender).send(any(SimpleMailMessage.class));

        long start = System.nanoTime();
        mailService.sendAfterCommit(REQUEST);
        Duration elapsed = Duration.ofNanos(System.nanoTime() - start);
        smtpRelease.countDown();

        assertThat(elapsed).isLessThan(Duration.ofSeconds(1));
    }

    @Configuration
    static class MailSenderConfig {
        @Bean
        JavaMailSender mailSender() {
            return mock(JavaMailSender.class);
        }
    }
}
