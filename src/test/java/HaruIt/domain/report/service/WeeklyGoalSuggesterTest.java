package HaruIt.domain.report.service;

import HaruIt.domain.report.dto.Summary;
import HaruIt.domain.users.entity.SleepSetting;
import HaruIt.domain.users.entity.User;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

class WeeklyGoalSuggesterTest {
    private static final LocalTime BED = LocalTime.of(23, 0);

    // 기본 목표: 23:00 취침, 07:00 기상 (8시간), 카페인 마감 17:00
    private static SleepSetting setting() {
        return new User("goal@haruit.test", "pw", "목표").getSleepSetting();
    }

    private static Summary summary(Double avgSleepMinutes) {
        return new Summary(avgSleepMinutes, 0, null, 0);
    }

    private static WeeklyRhythm rhythm(Integer deviation, Integer lateNights, Integer caffeineAfterCutoff) {
        return new WeeklyRhythm(7, deviation, lateNights, caffeineAfterCutoff, BED);
    }

    @Test
    void 마감_이후_카페인이_3회_이상이면_마감_시각_이후_카페인_끊기() {
        String goal = WeeklyGoalSuggester.suggest(summary(420.0), rhythm(20, 0, 3), setting());

        assertThat(goal).isEqualTo("17시 이후 카페인 마시지 않기");
    }

    @Test
    void 마감_이후_카페인이_2회면_카페인_규칙은_건너뛴다() {
        String goal = WeeklyGoalSuggester.suggest(summary(420.0), rhythm(20, 0, 2), setting());

        assertThat(goal).isNull();
    }

    @Test
    void 늦게_잔_날이_3일_이상이면_목표_취침_시각_전에_눕기() {
        String goal = WeeklyGoalSuggester.suggest(summary(420.0), rhythm(20, 3, 0), setting());

        assertThat(goal).isEqualTo("23시 전에 잠자리에 들기");
    }

    @Test
    void 카페인과_늦잠이_둘_다_걸리면_카페인을_먼저_고른다() {
        String goal = WeeklyGoalSuggester.suggest(summary(300.0), rhythm(90, 5, 4), setting());

        assertThat(goal).isEqualTo("17시 이후 카페인 마시지 않기");
    }

    @Test
    void 평균_수면이_6시간_미만이면_목표_수면_시간만큼_자기() {
        assertThat(WeeklyGoalSuggester.suggest(summary(359.0), rhythm(20, 0, 0), setting()))
                .isEqualTo("하루 8시간 자기");
        assertThat(WeeklyGoalSuggester.suggest(summary(360.0), rhythm(20, 0, 0), setting()))
                .isNull();
    }

    @Test
    void 목표_수면_시간이_평균보다_짧으면_수면_시간_목표는_건너뛴다() {
        SleepSetting setting = setting();
        setting.update(LocalTime.of(1, 30), LocalTime.of(7, 0)); // 목표 5시간 30분

        // 평균 5시간 45분: 6시간 미만이지만 목표보다 길다
        assertThat(WeeklyGoalSuggester.suggest(summary(345.0), rhythm(20, 0, 0), setting))
                .isNull();
    }

    @Test
    void 취침_시각_편차가_60분_이상이면_같은_시간에_잠들기() {
        String goal = WeeklyGoalSuggester.suggest(summary(420.0), rhythm(60, 0, 0), setting());

        assertThat(goal).isEqualTo("매일 같은 시간에 잠들기");
    }

    @Test
    void 목표_시각이_정각이_아니면_분까지_쓴다() {
        SleepSetting setting = setting();
        setting.update(LocalTime.of(22, 30), LocalTime.of(6, 0));

        assertThat(WeeklyGoalSuggester.suggest(summary(420.0), rhythm(20, 0, 3), setting))
                .isEqualTo("16시 30분 이후 카페인 마시지 않기");
        assertThat(WeeklyGoalSuggester.suggest(summary(420.0), rhythm(20, 3, 0), setting))
                .isEqualTo("22시 30분 전에 잠자리에 들기");
        assertThat(WeeklyGoalSuggester.suggest(summary(300.0), rhythm(20, 0, 0), setting))
                .isEqualTo("하루 7시간 30분 자기");
    }

    @Test
    void 기록이_부족해_지표가_null이면_추천하지_않는다() {
        String goal = WeeklyGoalSuggester.suggest(summary(null), rhythm(null, null, null), setting());

        assertThat(goal).isNull();
    }
}
