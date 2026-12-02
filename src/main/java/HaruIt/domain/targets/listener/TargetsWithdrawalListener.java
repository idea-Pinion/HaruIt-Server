package HaruIt.domain.targets.listener;

import HaruIt.domain.targets.repository.TargetCheckRepository;
import HaruIt.domain.targets.repository.TargetRepository;
import HaruIt.domain.users.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class TargetsWithdrawalListener {
    private final TargetRepository targetRepository;
    private final TargetCheckRepository checkRepository;

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void handle(UserWithdrawnEvent event) {
        Long userId = event.userId();
        checkRepository.deleteAllByUserId(userId);
        targetRepository.deleteAllByUserId(userId);
    }
}
