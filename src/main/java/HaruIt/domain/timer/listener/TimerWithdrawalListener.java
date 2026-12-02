package HaruIt.domain.timer.listener;

import HaruIt.domain.timer.repository.TimerRepository;
import HaruIt.domain.users.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class TimerWithdrawalListener {
    private final TimerRepository timerRepository;

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void handle(UserWithdrawnEvent event) {
        timerRepository.deleteAllByUserId(event.userId());
    }
}
