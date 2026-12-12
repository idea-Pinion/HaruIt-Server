package HaruIt.domain.report.service;

import HaruIt.domain.report.dto.Day;
import HaruIt.domain.report.dto.Summary;
import HaruIt.domain.report.dto.WeeklyReportResponse;
import HaruIt.domain.users.entity.SleepSetting;
import HaruIt.global.ai.AiOutputFilter;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.format.TextStyle;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Objects;

final class WeeklyCommentPrompt {
    static final String VERSION = "v2";
    static final int MAX_LENGTH = 500;

    static final String SYSTEM = """
            너는 고등학생의 한 주 생활 기록을 보고 짧은 돌아보기 코멘트를 써 주는 생활 습관 코치야.
            규칙:
            - 주어진 숫자만 근거로 말하고 없는 사실을 지어내지 마.
            - 의학적 판단, 진단, 질병명, 약, 영양제 이야기는 절대 하지 마. 걱정되는 패턴이 보이면 보호자나 선생님과 이야기해 보라고만 권해.
            - 체중, 외모, 다이어트 이야기는 하지 마.
            - 비난하거나 다른 학생과 비교하지 마. 잘한 점 1가지를 먼저 말하고, 다음 주에 해 볼 구체적인 행동 1가지를 제안해.
            - 기록이 적은 항목은 기록이 적어 판단하기 어렵다고 말해.
            - 수면 시간뿐 아니라 리듬도 봐. 취침 시각 편차가 크거나(약 60분 이상) 목표보다 늦게 잔 날이 많으면 매일 비슷한 시간에 눕는 습관을, 카페인 마감 이후 섭취가 있으면 마시는 시간을 앞당기는 것을 제안해. 다음 주 행동 제안은 이 중 가장 눈에 띄는 것 하나로 해.
            - 해요체로 3~4문장, 공백 포함 300자 이내. 마크다운, 이모지, 목록 없이 평문으로만 써.
            참고 기준: 청소년 권장 수면은 하루 8~10시간, 취침 시각은 일정할수록 좋고, 카페인은 취침 6시간 전부터 피하는 것이 좋음.
            """;

    private WeeklyCommentPrompt() {}

    static boolean hasNoData(Summary s) {
        return s.avgSleepMinutes() == null
                && s.totalStudyMinutes() == 0
                && s.avgCondition() == null
                && s.totalCaffeineMg() == 0;
    }

    static String userMessage(WeeklyReportResponse report, WeeklyRhythm rhythm) {
        StringBuilder sb = new StringBuilder("[이번 주 요일별 기록] (기록 없음은 -)\n");
        for (Day d : report.days()) {
            sb.append(d.date().getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.KOREAN))
                    .append(": 수면 ").append(d.sleepMinutes() == null ? "-" : hoursMinutes(d.sleepMinutes()))
                    .append(" / 공부 ").append(d.studyMinutes()).append("분")
                    .append(" / 컨디션 ").append(d.condition() == null ? "-" : d.condition() + "점(5점 만점)")
                    .append(" / 카페인 ").append(d.caffeineMg()).append("mg\n");
        }

        Summary s = report.summary();
        long sleepDays = report.days().stream().map(Day::sleepMinutes).filter(Objects::nonNull).count();
        long conditionDays = report.days().stream().map(Day::condition).filter(Objects::nonNull).count();
        sb.append("[주간 요약]\n")
                .append("수면 기록 ").append(sleepDays).append("일, 평균 수면 ")
                .append(s.avgSleepMinutes() == null ? "-" : hoursMinutes((int) Math.round(s.avgSleepMinutes()))).append('\n')
                .append("총 공부 ").append(s.totalStudyMinutes()).append("분\n")
                .append("컨디션 기록 ").append(conditionDays).append("일, 평균 컨디션 ")
                .append(s.avgCondition() == null ? "-" : s.avgCondition() + "점").append('\n')
                .append("총 카페인 ").append(s.totalCaffeineMg()).append("mg\n");

        sb.append("[수면 리듬] (기록 없음은 -)\n")
                .append("밤잠 기록 ").append(rhythm.nights()).append("일, 취침 시각 편차 ")
                .append(rhythm.bedtimeDeviationMinutes() == null ? "-" : "약 " + rhythm.bedtimeDeviationMinutes() + "분").append('\n')
                .append("목표 취침 시각(").append(rhythm.targetBedTime()).append(")보다 ")
                .append(WeeklyRhythm.LATE_GRACE_MINUTES).append("분 넘게 늦게 잔 날 ")
                .append(rhythm.lateNights() == null ? "-" : rhythm.lateNights() + "일").append('\n')
                .append("카페인 마감(목표 취침 ").append(SleepSetting.CAFFEINE_CUTOFF_HOURS).append("시간 전) 이후 섭취 ")
                .append(rhythm.caffeineAfterCutoff() == null ? "-" : rhythm.caffeineAfterCutoff() + "회");
        return sb.toString();
    }

    static String hash(String model, String userMessage) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((VERSION + '\n' + model + '\n' + SYSTEM + '\n' + userMessage).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    // 금칙어 검사·정리는 홈 응원 메시지와 같은 규칙을 쓴다
    static String sanitize(String raw) {
        return AiOutputFilter.clean(raw, MAX_LENGTH);
    }

    private static String hoursMinutes(int minutes) {
        return (minutes / 60) + "시간 " + (minutes % 60) + "분";
    }
}
