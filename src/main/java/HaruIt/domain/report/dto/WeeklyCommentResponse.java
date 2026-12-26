package HaruIt.domain.report.dto;

import java.time.LocalDate;

public record WeeklyCommentResponse(
        LocalDate weekStart,
        CommentStatus status,
        String comment,
        // 이번 주 목표로 바로 추가할 수 있는 한 줄 (규칙 기반, 해당 없으면 null)
        String suggestedGoal
) {
    public static WeeklyCommentResponse ready(LocalDate weekStart, String comment, String suggestedGoal) {
        return new WeeklyCommentResponse(weekStart, CommentStatus.READY, comment, suggestedGoal);
    }

    public static WeeklyCommentResponse noData(LocalDate weekStart) {
        return new WeeklyCommentResponse(weekStart, CommentStatus.NO_DATA, null, null);
    }

    // AI 코멘트를 못 만들어도 추천 목표는 규칙으로 계산되므로 함께 내려준다
    public static WeeklyCommentResponse unavailable(LocalDate weekStart, String suggestedGoal) {
        return new WeeklyCommentResponse(weekStart, CommentStatus.UNAVAILABLE, null, suggestedGoal);
    }
}
