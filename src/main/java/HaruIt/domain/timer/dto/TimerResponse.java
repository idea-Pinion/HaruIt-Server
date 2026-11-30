package HaruIt.domain.timer.dto;

import HaruIt.domain.timer.entity.Timer;

import java.time.Clock;
import java.time.LocalDateTime;

public record TimerResponse(
        boolean running,
        String subject,
        LocalDateTime startedAt,
        long elapsedSeconds
) {
    public static final TimerResponse IDLE =
            new TimerResponse(false, null, null, 0);
    public static TimerResponse of(Timer t, Clock clock) {
        return new TimerResponse(true, t.getSubject(),
                LocalDateTime.ofInstant(t.getStartedAt(), clock.getZone()),
                t.elapsed(clock.instant()).toSeconds());
    }
}
