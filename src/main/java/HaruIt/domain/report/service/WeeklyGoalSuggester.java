package HaruIt.domain.report.service;

import HaruIt.domain.report.dto.Summary;
import HaruIt.domain.users.entity.SleepSetting;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * 주간 지표로 "이번 주 목표" 한 줄을 고른다.
 * AI 코멘트는 자유 문장이라 목표로 바로 쓸 수 없으므로, 같은 지표를 규칙으로 판단해 구조화된 문구를 만든다.
 * AI를 호출하지 않으므로 같은 기록이면 항상 같은 결과가 나오고 응답 시간에도 영향이 없다.
 * 위에서부터 먼저 걸리는 규칙 하나만 쓴다 (바로 행동으로 옮기기 쉬운 순서).
 */
final class WeeklyGoalSuggester {
    static final int LATE_CAFFEINE_THRESHOLD = 3;
    static final int LATE_NIGHTS_THRESHOLD = 3;
    static final int SHORT_SLEEP_MINUTES = 6 * 60;
    static final int IRREGULAR_DEVIATION_MINUTES = 60;

    private WeeklyGoalSuggester() {}

    /** 해당하는 규칙이 없으면 null */
    static String suggest(Summary summary, WeeklyRhythm rhythm, SleepSetting setting) {
        if (atLeast(rhythm.caffeineAfterCutoff(), LATE_CAFFEINE_THRESHOLD)) {
            LocalTime cutoff = setting.caffeineCutoffOf(LocalDate.EPOCH).toLocalTime();
            return clock(cutoff) + " 이후 카페인 마시지 않기";
        }
        if (atLeast(rhythm.lateNights(), LATE_NIGHTS_THRESHOLD)) {
            return clock(setting.getTargetBedTime()) + " 전에 잠자리에 들기";
        }
        Double avgSleep = summary.avgSleepMinutes();
        // 목표 수면 시간이 지금 평균보다 짧으면 "덜 자라"는 목표가 되므로 건너뛴다
        if (avgSleep != null && avgSleep < SHORT_SLEEP_MINUTES
                && avgSleep < setting.targetSleepDuration().toMinutes()) {
            return "하루 " + duration(setting.targetSleepDuration()) + " 자기";
        }
        if (atLeast(rhythm.bedtimeDeviationMinutes(), IRREGULAR_DEVIATION_MINUTES)) {
            return "매일 같은 시간에 잠들기";
        }
        return null;
    }

    private static boolean atLeast(Integer value, int threshold) {
        return value != null && value >= threshold;
    }

    // 23:00 → "23시", 22:30 → "22시 30분"
    static String clock(LocalTime time) {
        return time.getMinute() == 0
                ? time.getHour() + "시"
                : time.getHour() + "시 " + time.getMinute() + "분";
    }

    // 8시간 → "8시간", 7시간 30분 → "7시간 30분"
    static String duration(Duration d) {
        long hours = d.toHours();
        int minutes = d.toMinutesPart();
        return minutes == 0 ? hours + "시간" : hours + "시간 " + minutes + "분";
    }
}
