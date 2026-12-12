package HaruIt.domain.report.service;

import HaruIt.domain.report.dto.Day;
import HaruIt.domain.report.dto.Summary;
import HaruIt.domain.report.dto.WeeklyReportResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WeeklyCommentPromptTest {
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 30);
    private static final WeeklyRhythm NO_RHYTHM = new WeeklyRhythm(0, null, null, null, LocalTime.of(23, 0));

    @Test
    void 기록이_하나도_없으면_데이터_없음() {
        assertThat(WeeklyCommentPrompt.hasNoData(new Summary(null, 0, null, 0))).isTrue();
        assertThat(WeeklyCommentPrompt.hasNoData(new Summary(null, 30, null, 0))).isFalse();
    }

    @Test
    void 입력에는_요일별_집계_숫자만_들어간다() {
        WeeklyReportResponse report = new WeeklyReportResponse(MONDAY, MONDAY.plusDays(6),
                new Summary(430.0, 120, 4.0, 80),
                List.of(new Day(MONDAY, 430, 120, 4, 80),
                        new Day(MONDAY.plusDays(1), null, 0, null, 0)));

        String message = WeeklyCommentPrompt.userMessage(report, NO_RHYTHM);

        assertThat(message)
                .contains("월요일: 수면 7시간 10분 / 공부 120분 / 컨디션 4점(5점 만점) / 카페인 80mg")
                .contains("화요일: 수면 - / 공부 0분 / 컨디션 - / 카페인 0mg")
                .contains("수면 기록 1일, 평균 수면 7시간 10분")
                .contains("총 카페인 80mg");
    }

    @Test
    void 수면_리듬_지표가_입력에_들어간다() {
        WeeklyReportResponse report = new WeeklyReportResponse(MONDAY, MONDAY.plusDays(6),
                new Summary(430.0, 0, null, 0), List.of(new Day(MONDAY, 430, 0, null, 0)));

        String message = WeeklyCommentPrompt.userMessage(report,
                new WeeklyRhythm(5, 45, 2, 3, LocalTime.of(23, 0)));

        assertThat(message)
                .contains("밤잠 기록 5일, 취침 시각 편차 약 45분")
                .contains("목표 취침 시각(23:00)보다 30분 넘게 늦게 잔 날 2일")
                .contains("카페인 마감(목표 취침 6시간 전) 이후 섭취 3회");
    }

    @Test
    void 리듬_기록이_없으면_대시로_표시한다() {
        WeeklyReportResponse report = new WeeklyReportResponse(MONDAY, MONDAY.plusDays(6),
                new Summary(null, 30, null, 0), List.of(new Day(MONDAY, null, 30, null, 0)));

        assertThat(WeeklyCommentPrompt.userMessage(report, NO_RHYTHM))
                .contains("밤잠 기록 0일, 취침 시각 편차 -")
                .contains("늦게 잔 날 -")
                .contains("이후 섭취 -");
    }

    @Test
    void 입력이나_모델이_바뀌면_해시가_달라진다() {
        String hash = WeeklyCommentPrompt.hash("model-a", "입력");

        assertThat(hash).hasSize(64).isEqualTo(WeeklyCommentPrompt.hash("model-a", "입력"));
        assertThat(WeeklyCommentPrompt.hash("model-a", "입력2")).isNotEqualTo(hash);
        assertThat(WeeklyCommentPrompt.hash("model-b", "입력")).isNotEqualTo(hash);
    }

    @Test
    void 마크다운과_줄바꿈을_정리한다() {
        assertThat(WeeklyCommentPrompt.sanitize("  **잘했어요.**\n\n다음 주엔   일찍 자 봐요.  "))
                .isEqualTo("잘했어요. 다음 주엔 일찍 자 봐요.");
    }

    @Test
    void 의료_표현이_있으면_버린다() {
        assertThat(WeeklyCommentPrompt.sanitize("불면증이 의심돼요.")).isNull();
        assertThat(WeeklyCommentPrompt.sanitize("수면제를 고려해 보세요.")).isNull();
        assertThat(WeeklyCommentPrompt.sanitize("   ")).isNull();
    }

    @Test
    void 너무_길면_자른다() {
        assertThat(WeeklyCommentPrompt.sanitize("가".repeat(800))).hasSize(WeeklyCommentPrompt.MAX_LENGTH);
    }
}
