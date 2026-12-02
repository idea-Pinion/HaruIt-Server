package HaruIt.domain.timer.listener;

import HaruIt.domain.timer.repository.TimerRepository;
import HaruIt.domain.users.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TimerWithdrawalListener {
    private final TimerRepository timerRepository;

    @EventListener
    public void handle(UserWithdrawnEvent event) {
        timerRepository.deleteAllByUserId(event.userId());
    }
}
