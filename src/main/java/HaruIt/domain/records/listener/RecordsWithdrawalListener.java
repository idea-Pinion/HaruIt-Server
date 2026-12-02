package HaruIt.domain.records.listener;

import HaruIt.domain.records.repository.CaffeineIntakeRepository;
import HaruIt.domain.records.repository.CaffeineItemRepository;
import HaruIt.domain.records.repository.ConditionRepository;
import HaruIt.domain.records.repository.SleepRepository;
import HaruIt.domain.records.repository.StudyRepository;
import HaruIt.domain.users.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class RecordsWithdrawalListener {
    private final SleepRepository sleepRepository;
    private final StudyRepository studyRepository;
    private final ConditionRepository conditionRepository;
    private final CaffeineIntakeRepository caffeineIntakeRepository;
    private final CaffeineItemRepository caffeineItemRepository;

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void handle(UserWithdrawnEvent event) {
        Long userId = event.userId();
        sleepRepository.deleteAllByUserId(userId);
        studyRepository.deleteAllByUserId(userId);
        conditionRepository.deleteAllByUserId(userId);
        caffeineIntakeRepository.deleteAllByUserId(userId);
        // preset 음료(userId = null)는 조건에 걸리지 않으므로 안전
        caffeineItemRepository.deleteAllByUserId(userId);
    }
}
