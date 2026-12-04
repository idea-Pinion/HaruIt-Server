package HaruIt.global.util;

import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;

import java.time.DayOfWeek;
import java.time.LocalDate;

public final class WeekStart {
    private WeekStart() {}

    public static LocalDate requireMonday(LocalDate weekStart) {
        if (weekStart.getDayOfWeek() != DayOfWeek.MONDAY)
            throw new CustomException(ErrorCode.INVALID_INPUT, "weekStart는 월요일이어야 합니다.");
        return weekStart;
    }
}
