package HaruIt.domain.report.service;

import HaruIt.domain.report.dto.Day;
import HaruIt.domain.report.dto.Summary;
import HaruIt.domain.report.dto.WeeklyReportResponse;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.format.TextStyle;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

final class WeeklyCommentPrompt {
    static final String VERSION = "v1";
    static final int MAX_LENGTH = 500;

    static final String SYSTEM = """
            너는 고등학생의 한 주 생활 기록을 보고 짧은 돌아보기 코멘트를 써 주는 생활 습관 코치야.
            규칙:
            - 주어진 숫자만 근거로 말하고 없는 사실을 지어내지 마.
            - 의학적 판단, 진단, 질병명, 약, 영양제 이야기는 절대 하지 마. 걱정되는 패턴이 보이면 보호자나 선생님과 이야기해 보라고만 권해.
            - 체중, 외모, 다이어트 이야기는 하지 마.
            - 비난하거나 다른 학생과 비교하지 마. 잘한 점 1가지를 먼저 말하고, 다음 주에 해 볼 구체적인 행동 1가지를 제안해.
            - 기록이 적은 항목은 기록이 적어 판단하기 어렵다고 말해.
            - 해요체로 3~4문장, 공백 포함 300자 이내. 마크다운, 이모지, 목록 없이 평문으로만 써.
            참고 기준: 청소년 권장 수면은 하루 8~10시간, 카페인은 취침 6시간 전부터 피하는 것이 좋음.
            """;

    // 안전 규칙을 어긴 응답은 버린다 (프롬프트만으로는 100% 보장되지 않으므로 2차 방어)
    private static final List<String> BLOCKED_WORDS = List.of(
            "진단", "처방", "질환", "장애", "우울", "불면증", "수면제", "약물", "다이어트");

    private WeeklyCommentPrompt() {}

    static boolean hasNoData(Summary s) {
        return s.avgSleepMinutes() == null
                && s.totalStudyMinutes() == 0
                && s.avgCondition() == null
                && s.totalCaffeineMg() == 0;
    }

    static String userMessage(WeeklyReportResponse report) {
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
                .append("총 카페인 ").append(s.totalCaffeineMg()).append("mg");
        return sb.toString();
    }

    static String hash(String model, String userMessage) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((VERSION + '\n' + model + '\n' + userMessage).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    static String sanitize(String raw) {
        String text = raw.replace("*", "").replace("#", "").replaceAll("\\s+", " ").strip();
        if (text.isEmpty() || BLOCKED_WORDS.stream().anyMatch(text::contains))
            return null;
        return text.length() > MAX_LENGTH ? text.substring(0, MAX_LENGTH) : text;
    }

    private static String hoursMinutes(int minutes) {
        return (minutes / 60) + "시간 " + (minutes % 60) + "분";
    }
}
