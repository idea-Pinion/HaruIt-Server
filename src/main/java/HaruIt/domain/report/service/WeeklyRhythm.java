package HaruIt.domain.report.service;

import HaruIt.domain.records.entity.CaffeineIntake;
import HaruIt.domain.records.entity.Sleep;
import HaruIt.domain.users.entity.SleepSetting;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.maxBy;

/**
 * 주간 AI 코멘트용 수면 리듬 지표 (집계 숫자만, 개인정보 없음).
 *
 * @param nights                   밤잠으로 본 날 수 (18:00~08:00에 누운 수면 중 기상일마다 가장 긴 것)
 * @param bedtimeDeviationMinutes  밤잠 취침 시각의 표준편차(분). 밤잠이 2일 미만이면 null
 * @param lateNights               목표 취침 시각보다 30분 넘게 늦게 잔 날 수. 밤잠이 없으면 null
 * @param caffeineAfterCutoff      카페인 마감(취침 6시간 전) ~ 목표 수면 중간 사이 섭취 횟수. 섭취 기록이 없으면 null
 * @param targetBedTime            목표 취침 시각
 */
record WeeklyRhythm(
        int nights,
        Integer bedtimeDeviationMinutes,
        Integer lateNights,
        Integer caffeineAfterCutoff,
        LocalTime targetBedTime
) {
    // 이 사이에 누운 수면만 밤잠으로 본다. 길이로 거르면 밤새다 새벽에 짧게 잔 날이 빠진다
    static final LocalTime NIGHT_FROM = LocalTime.of(18, 0);
    static final LocalTime NIGHT_UNTIL = LocalTime.of(8, 0);
    static final int LATE_GRACE_MINUTES = 30;

    static WeeklyRhythm of(List<Sleep> sleeps, List<CaffeineIntake> intakes, SleepSetting setting) {
        Map<LocalDate, Optional<Sleep>> longestPerDay = sleeps.stream()
                .filter(s -> isNightBedTime(s.getBedTime().toLocalTime()))
                .collect(groupingBy(Sleep::getSleepDate, maxBy(Comparator.comparingLong(Sleep::getSleepMinutes))));
        List<Integer> bedMinutes = longestPerDay.values().stream()
                .flatMap(Optional::stream)
                .map(s -> fromNoon(s.getBedTime().toLocalTime()))
                .toList();

        int nights = bedMinutes.size();
        int target = fromNoon(setting.getTargetBedTime());

        Integer deviation = nights < 2 ? null : (int) Math.round(standardDeviation(bedMinutes));
        Integer late = nights == 0 ? null
                : (int) bedMinutes.stream().filter(m -> m > target + LATE_GRACE_MINUTES).count();
        Integer afterCutoff = intakes.isEmpty() ? null
                : (int) intakes.stream().filter(i -> isAfterCutoff(i.getIntakeAt(), setting)).count();

        return new WeeklyRhythm(nights, deviation, late, afterCutoff, setting.getTargetBedTime());
    }

    static int fromNoon(LocalTime time) {
        return Math.floorMod(time.getHour() * 60 + time.getMinute() - 12 * 60, 24 * 60);
    }

    static boolean isNightBedTime(LocalTime time) {
        int m = fromNoon(time);
        return m >= fromNoon(NIGHT_FROM) && m < fromNoon(NIGHT_UNTIL);
    }

    static boolean isAfterCutoff(LocalDateTime at, SleepSetting setting) {
        LocalDate night = setting.nightOf(at);
        LocalDateTime sleepMidpoint = setting.bedTimeOf(night).plus(setting.targetSleepDuration().dividedBy(2));
        return !at.isBefore(setting.caffeineCutoffOf(night)) && at.isBefore(sleepMidpoint);
    }

    private static double standardDeviation(List<Integer> values) {
        double mean = values.stream().mapToInt(Integer::intValue).average().orElse(0);
        double variance = values.stream().mapToDouble(v -> (v - mean) * (v - mean)).average().orElse(0);
        return Math.sqrt(variance);
    }
}
