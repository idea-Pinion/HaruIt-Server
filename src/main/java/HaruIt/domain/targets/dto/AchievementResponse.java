package HaruIt.domain.targets.dto;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public record AchievementResponse(
        Long targetId,
        LocalDate from,
        LocalDate to,
        long totalDays,
        long checkedDays,
        double rate
) {}
