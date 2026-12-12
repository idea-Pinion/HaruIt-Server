package HaruIt.domain.home.service;

import HaruIt.domain.home.dto.HomeMessageResponse;
import HaruIt.domain.home.repository.DailyCheerMessageRepository;
import HaruIt.global.ai.AiClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class HomeMessageService {
    private final Clock clock;
    private final DailyCheerMessageRepository repository;
    private final AiClient aiClient;

    public HomeMessageResponse getToday() {
        return getFor(LocalDate.now(clock));
    }

    public HomeMessageResponse getFor(LocalDate date) {
        return repository.findById(date)
                .map(m -> new HomeMessageResponse(date, m.getMessage(), true))
                .orElseGet(() -> new HomeMessageResponse(date, CheerMessages.fallback(date), false));
    }

    public boolean generateIfAbsent(LocalDate date) {
        if (repository.existsById(date) || !aiClient.isEnabled())
            return false;

        Optional<String> message = aiClient.complete(CheerMessages.SYSTEM, CheerMessages.userMessage(date))
                .map(CheerMessages::sanitize);
        if (message.isEmpty()) {
            log.info("[home-message] {} 응원 문구 생성 실패, 기본 문구 사용", date);
            return false;
        }

        repository.insertIfAbsent(date, message.get(), aiClient.model(), clock.instant());
        return true;
    }
}
