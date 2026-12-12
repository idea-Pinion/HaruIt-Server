package HaruIt.domain.home.scheduler;

import HaruIt.domain.home.service.HomeMessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "haruit.scheduling", name = "enabled", havingValue = "true", matchIfMissing = true)
public class HomeMessageJob {
    private final HomeMessageService homeMessageService;
    private final Clock clock;

    @Scheduled(cron = "0 5 * * * *", zone = "Asia/Seoul")
    public void hourly() {
        LocalDate today = LocalDate.now(clock);
        homeMessageService.generateIfAbsent(today);
        homeMessageService.generateIfAbsent(today.plusDays(1)); // 자정 전에 다음 날 문구를 미리 만든다
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        homeMessageService.generateIfAbsent(LocalDate.now(clock));
    }
}
