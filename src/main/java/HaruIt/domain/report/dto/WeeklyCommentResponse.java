package HaruIt.domain.report.dto;

import java.time.LocalDate;

public record WeeklyCommentResponse(
        LocalDate weekStart,
        CommentStatus status,
        String comment
) {
    public static WeeklyCommentResponse ready(LocalDate weekStart, String comment) {
        return new WeeklyCommentResponse(weekStart, CommentStatus.READY, comment);
    }

    public static WeeklyCommentResponse noData(LocalDate weekStart) {
        return new WeeklyCommentResponse(weekStart, CommentStatus.NO_DATA, null);
    }

    public static WeeklyCommentResponse unavailable(LocalDate weekStart) {
        return new WeeklyCommentResponse(weekStart, CommentStatus.UNAVAILABLE, null);
    }
}
