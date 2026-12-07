package HaruIt.global.util;

import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WeekStartTest {
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 30);

    @Test
    void 월요일이면_그대로_반환한다() {
        assertThat(WeekStart.requireMonday(MONDAY)).isEqualTo(MONDAY);
    }

    @Test
    void 월요일이_아니면_INVALID_INPUT_예외가_발생한다() {
        for (int plus = 1; plus <= 6; plus++) {
            LocalDate notMonday = MONDAY.plusDays(plus);
            assertThatThrownBy(() -> WeekStart.requireMonday(notMonday))
                    .as(notMonday.getDayOfWeek().name())
                    .isInstanceOfSatisfying(CustomException.class,
                            e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_INPUT));
        }
    }
}
