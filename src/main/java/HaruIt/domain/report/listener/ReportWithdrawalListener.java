package HaruIt.domain.report.listener;

import HaruIt.domain.report.repository.WeeklyReportCommentRepository;
import HaruIt.domain.users.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class ReportWithdrawalListener {
    private final WeeklyReportCommentRepository commentRepository;

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void handle(UserWithdrawnEvent event) {
        commentRepository.deleteAllByUserId(event.userId());
    }
}
