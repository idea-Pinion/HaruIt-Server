package HaruIt.domain.targets.dto;

import java.time.LocalDate;

public record AchievementResponse(
        Long targetId,
        LocalDate from,
        LocalDate to,
        long totalDays,
        long checkedDays,
        double rate
) {}
