package HaruIt.domain.users.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

class SleepSettingTest {
    private static final LocalDate NIGHT = LocalDate.of(2026, 12, 1);

    private static SleepSetting setting(LocalTime bed, LocalTime wake) {
        SleepSetting s = new SleepSetting();
        s.update(bed, wake);
        return s;
    }

    @Test
    void 자정_전_취침이면_같은_날() {
        SleepSetting s = setting(LocalTime.of(23, 0), LocalTime.of(7, 0));

        assertThat(s.bedTimeOf(NIGHT)).isEqualTo(NIGHT.atTime(23, 0));
        assertThat(s.caffeineCutoffOf(NIGHT)).isEqualTo(NIGHT.atTime(17, 0));
    }

    @Test
    void 자정_이후_취침이면_다음_날() {
        SleepSetting s = setting(LocalTime.of(0, 30), LocalTime.of(7, 30));

        assertThat(s.bedTimeOf(NIGHT)).isEqualTo(NIGHT.plusDays(1).atTime(0, 30));
        assertThat(s.caffeineCutoffOf(NIGHT)).isEqualTo(NIGHT.atTime(18, 30));
    }

    @Test
    void 기상_시각_전은_전날_밤으로_본다() {
        SleepSetting s = setting(LocalTime.of(23, 0), LocalTime.of(7, 0));

        assertThat(s.nightOf(LocalDateTime.of(2026, 12, 2, 1, 0))).isEqualTo(NIGHT);
        assertThat(s.nightOf(LocalDateTime.of(2026, 12, 2, 7, 0))).isEqualTo(NIGHT.plusDays(1));
        assertThat(s.nightOf(LocalDateTime.of(2026, 12, 1, 22, 0))).isEqualTo(NIGHT);
    }
}
