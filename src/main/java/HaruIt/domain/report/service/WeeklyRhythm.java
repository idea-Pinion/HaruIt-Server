package HaruIt.domain.report.service;

import HaruIt.domain.records.entity.CaffeineIntake;
import HaruIt.domain.records.entity.Sleep;
import HaruIt.domain.users.entity.SleepSetting;

import java.time.LocalDate;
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
 * @param nights                   밤잠으로 본 날 수 (기상일마다 가장 긴 수면, 3시간 이상)
 * @param bedtimeDeviationMinutes  밤잠 취침 시각의 표준편차(분). 밤잠이 2일 미만이면 null
 * @param lateNights               목표 취침 시각보다 30분 넘게 늦게 잔 날 수. 밤잠이 없으면 null
 * @param caffeineAfterCutoff      카페인 마감(취침 6시간 전) 이후 섭취 횟수. 섭취 기록이 없으면 null
 * @param targetBedTime            목표 취침 시각
 */
record WeeklyRhythm(
        int nights,
        Integer bedtimeDeviationMinutes,
        Integer lateNights,
        Integer caffeineAfterCutoff,
        LocalTime targetBedTime
) {
    // 이보다 짧은 수면은 낮잠으로 보고 리듬 계산에서 뺀다
    static final int MIN_NIGHT_SLEEP_MINUTES = 180;
    static final int LATE_GRACE_MINUTES = 30;

    static WeeklyRhythm of(List<Sleep> sleeps, List<CaffeineIntake> intakes, SleepSetting setting) {
        Map<LocalDate, Optional<Sleep>> longestPerDay = sleeps.stream()
                .collect(groupingBy(Sleep::getSleepDate, maxBy(Comparator.comparingLong(Sleep::getSleepMinutes))));
        List<Integer> bedMinutes = longestPerDay.values().stream()
                .flatMap(Optional::stream)
                .filter(s -> s.getSleepMinutes() >= MIN_NIGHT_SLEEP_MINUTES)
                .map(s -> fromNoon(s.getBedTime().toLocalTime()))
                .toList();

        int nights = bedMinutes.size();
        int target = fromNoon(setting.getTargetBedTime());

        Integer deviation = nights < 2 ? null : (int) Math.round(standardDeviation(bedMinutes));
        Integer late = nights == 0 ? null
                : (int) bedMinutes.stream().filter(m -> m > target + LATE_GRACE_MINUTES).count();
        Integer afterCutoff = intakes.isEmpty() ? null
                : (int) intakes.stream()
                .filter(i -> !i.getIntakeAt().isBefore(setting.caffeineCutoffOf(setting.nightOf(i.getIntakeAt()))))
                .count();

        return new WeeklyRhythm(nights, deviation, late, afterCutoff, setting.getTargetBedTime());
    }

    static int fromNoon(LocalTime time) {
        return Math.floorMod(time.getHour() * 60 + time.getMinute() - 12 * 60, 24 * 60);
    }

    private static double standardDeviation(List<Integer> values) {
        double mean = values.stream().mapToInt(Integer::intValue).average().orElse(0);
        double variance = values.stream().mapToDouble(v -> (v - mean) * (v - mean)).average().orElse(0);
        return Math.sqrt(variance);
    }
}
