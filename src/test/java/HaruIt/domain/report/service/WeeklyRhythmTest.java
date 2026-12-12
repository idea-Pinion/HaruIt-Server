package HaruIt.domain.report.service;

import HaruIt.domain.records.entity.CaffeineIntake;
import HaruIt.domain.records.entity.CaffeineItem;
import HaruIt.domain.records.entity.Sleep;
import HaruIt.domain.users.entity.SleepSetting;
import HaruIt.domain.users.entity.User;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WeeklyRhythmTest {
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 30);
    private static final CaffeineItem COFFEE = CaffeineItem.preset("아메리카노", 150);

    // 기본 목표: 23:00 취침, 07:00 기상
    private static SleepSetting setting() {
        return new User("rhythm@haruit.test", "pw", "리듬").getSleepSetting();
    }

    private static Sleep night(LocalDate bedDate, int bedHour, int bedMinute, int minutes) {
        LocalDateTime bed = bedDate.atTime(bedHour, bedMinute);
        return new Sleep(1L, bed, bed.plusMinutes(minutes));
    }

    private static CaffeineIntake intake(LocalDateTime at) {
        return new CaffeineIntake(1L, COFFEE, at);
    }

    @Test
    void 정오_기준으로_옮기면_자정_전후가_연속된다() {
        assertThat(WeeklyRhythm.fromNoon(LocalTime.of(12, 0))).isZero();
        assertThat(WeeklyRhythm.fromNoon(LocalTime.of(23, 50))).isEqualTo(710);
        assertThat(WeeklyRhythm.fromNoon(LocalTime.of(0, 10))).isEqualTo(730);
    }

    @Test
    void 취침_시각_편차를_분_단위로_계산한다() {
        // 23:00, 00:00, 23:30 → 평균 23:30, 표준편차 √600 ≈ 24분
        List<Sleep> sleeps = List.of(
                night(MONDAY, 23, 0, 420),
                night(MONDAY.plusDays(2), 0, 0, 420),
                night(MONDAY.plusDays(2), 23, 30, 420));

        WeeklyRhythm rhythm = WeeklyRhythm.of(sleeps, List.of(), setting());

        assertThat(rhythm.nights()).isEqualTo(3);
        assertThat(rhythm.bedtimeDeviationMinutes()).isEqualTo(24);
    }

    @Test
    void 자정을_넘나드는_취침도_편차가_작게_나온다() {
        // 23:50, 00:10 → 실제 차이 20분이므로 편차 10분 (자정 처리 실수 시 700분대가 나옴)
        List<Sleep> sleeps = List.of(night(MONDAY, 23, 50, 420), night(MONDAY.plusDays(2), 0, 10, 420));

        assertThat(WeeklyRhythm.of(sleeps, List.of(), setting()).bedtimeDeviationMinutes()).isEqualTo(10);
    }

    @Test
    void 낮잠은_리듬_계산에서_뺀다() {
        List<Sleep> sleeps = List.of(
                night(MONDAY, 23, 0, 420),                       // 화요일 기상 밤잠
                night(MONDAY.plusDays(1), 14, 0, 40),            // 화요일 낮잠 (같은 기상일, 더 짧음)
                night(MONDAY.plusDays(3), 15, 0, 60));           // 목요일 낮잠만 있음 (15:00 취침 → 밤잠 시간대 밖)

        WeeklyRhythm rhythm = WeeklyRhythm.of(sleeps, List.of(), setting());

        assertThat(rhythm.nights()).isEqualTo(1);
        assertThat(rhythm.bedtimeDeviationMinutes()).isNull();
        assertThat(rhythm.lateNights()).isZero();
    }

    @Test
    void 목표보다_30분_넘게_늦게_잔_날을_센다() {
        List<Sleep> sleeps = List.of(
                night(MONDAY, 23, 20, 420),                       // 20분 늦음 → 아님
                night(MONDAY.plusDays(1), 23, 40, 420),           // 40분 늦음
                night(MONDAY.plusDays(3), 1, 0, 360));            // 2시간 늦음

        assertThat(WeeklyRhythm.of(sleeps, List.of(), setting()).lateNights()).isEqualTo(2);
    }

    @Test
    void 카페인_마감_이후_섭취를_센다() {
        // 목표 23:00 → 마감 17:00
        List<CaffeineIntake> intakes = List.of(
                intake(MONDAY.atTime(16, 0)),                     // 마감 전
                intake(MONDAY.atTime(17, 0)),                     // 마감 시각 정각 → 포함
                intake(MONDAY.atTime(22, 0)),
                intake(MONDAY.plusDays(1).atTime(1, 0)),          // 기상 전 → 월요일 밤으로 봄
                intake(MONDAY.plusDays(1).atTime(9, 0)));         // 화요일 아침

        assertThat(WeeklyRhythm.of(List.of(), intakes, setting()).caffeineAfterCutoff()).isEqualTo(3);
    }

    @Test
    void 자정_이후_취침_목표면_마감도_그만큼_늦어진다() {
        SleepSetting late = setting();
        late.update(LocalTime.of(0, 30), LocalTime.of(7, 30));   // 마감 18:30

        List<CaffeineIntake> intakes = List.of(intake(MONDAY.atTime(18, 0)), intake(MONDAY.atTime(19, 0)));

        assertThat(WeeklyRhythm.of(List.of(), intakes, late).caffeineAfterCutoff()).isEqualTo(1);
    }

    @Test
    void 기록이_없으면_null() {
        WeeklyRhythm rhythm = WeeklyRhythm.of(List.of(), List.of(), setting());

        assertThat(rhythm.nights()).isZero();
        assertThat(rhythm.bedtimeDeviationMinutes()).isNull();
        assertThat(rhythm.lateNights()).isNull();
        assertThat(rhythm.caffeineAfterCutoff()).isNull();
        assertThat(rhythm.targetBedTime()).isEqualTo(LocalTime.of(23, 0));
    }

    @Test
    void 새벽에_짧게_잔_날도_밤잠으로_센다() {
        // 밤새다 04:00에 누워 2시간 30분 잔 날 → 길이로 거르면 빠지는, 가장 늦게 잔 날
        List<Sleep> sleeps = List.of(
                night(MONDAY, 23, 0, 420),
                night(MONDAY.plusDays(2), 4, 0, 150));

        WeeklyRhythm rhythm = WeeklyRhythm.of(sleeps, List.of(), setting());

        assertThat(rhythm.nights()).isEqualTo(2);
        assertThat(rhythm.lateNights()).isEqualTo(1);
    }

    @Test
    void 기상_직전_아침_카페인은_마감_이후로_세지_않는다() {
        // 목표 23:00~07:00 → 수면 중간 03:00. 06:45 아침 커피는 밤 수면과 무관
        List<CaffeineIntake> intakes = List.of(intake(MONDAY.plusDays(1).atTime(6, 45)));

        assertThat(WeeklyRhythm.of(List.of(), intakes, setting()).caffeineAfterCutoff()).isZero();
    }
}
