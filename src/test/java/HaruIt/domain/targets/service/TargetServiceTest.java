package HaruIt.domain.targets.service;

import HaruIt.domain.targets.dto.TargetResponse;
import HaruIt.domain.targets.entity.Target;
import HaruIt.domain.targets.repository.TargetCheckRepository;
import HaruIt.domain.targets.repository.TargetRepository;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TargetServiceTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 1);
    private static final Long USER_ID = 1L;
    private static final Long TARGET_ID = 10L;

    private TargetRepository targetRepository;
    private TargetCheckRepository checkRepository;
    private TargetService service;

    @BeforeEach
    void setUp() {
        targetRepository = mock(TargetRepository.class);
        checkRepository = mock(TargetCheckRepository.class);
        Clock clock = Clock.fixed(TODAY.atStartOfDay(ZONE).toInstant(), ZONE);
        service = new TargetService(targetRepository, checkRepository, clock);
    }

    @Test
    void 과거에_시작한_목표를_삭제하면_종료일만_기록하고_과거_체크는_유지한다() {
        Target target = target(LocalDate.of(2026, 11, 1));
        when(targetRepository.findByIdAndUserIdAndEndDateIsNull(TARGET_ID, USER_ID))
                .thenReturn(Optional.of(target));
        // bulk delete(clearAutomatically) 전에 end()가 먼저 호출돼야 dirty checking이 유실되지 않는다
        doAnswer(inv -> {
            assertThat(target.getEndDate()).isEqualTo(TODAY);
            return null;
        }).when(checkRepository).deleteAllByTargetIdFrom(TARGET_ID, TODAY);

        service.delete(USER_ID, TARGET_ID);

        assertThat(target.getEndDate()).isEqualTo(TODAY);
        verify(checkRepository).deleteAllByTargetIdFrom(TARGET_ID, TODAY);
        verify(checkRepository, never()).deleteAllByTargetId(any());
        verify(targetRepository, never()).delete(any());
    }

    @Test
    void 오늘_만든_목표를_삭제하면_체크와_함께_완전히_삭제한다() {
        Target target = target(TODAY);
        when(targetRepository.findByIdAndUserIdAndEndDateIsNull(TARGET_ID, USER_ID))
                .thenReturn(Optional.of(target));

        service.delete(USER_ID, TARGET_ID);

        verify(checkRepository).deleteAllByTargetId(TARGET_ID);
        verify(targetRepository).delete(target);
        verify(checkRepository, never()).deleteAllByTargetIdFrom(any(), any());
        assertThat(target.getEndDate()).isNull();
    }

    @Test
    void 종료된_목표는_다시_삭제할_수_없다() {
        when(targetRepository.findByIdAndUserIdAndEndDateIsNull(TARGET_ID, USER_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(USER_ID, TARGET_ID))
                .isInstanceOfSatisfying(CustomException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.TARGET_NOT_FOUND));
    }

    @Test
    void 종료된_목표도_종료일_전_날짜는_체크할_수_있다() {
        Target target = target(LocalDate.of(2026, 11, 1));
        target.end(LocalDate.of(2026, 11, 20));
        when(targetRepository.findByIdAndUserId(TARGET_ID, USER_ID)).thenReturn(Optional.of(target));

        service.check(USER_ID, TARGET_ID, LocalDate.of(2026, 11, 5));

        verify(checkRepository).insertIfAbsent(TARGET_ID, LocalDate.of(2026, 11, 5));
    }

    @Test
    void 종료일부터는_체크할_수_없다() {
        Target target = target(LocalDate.of(2026, 11, 1));
        target.end(LocalDate.of(2026, 11, 20));
        when(targetRepository.findByIdAndUserId(TARGET_ID, USER_ID)).thenReturn(Optional.of(target));

        assertThatThrownBy(() -> service.check(USER_ID, TARGET_ID, LocalDate.of(2026, 11, 20)))
                .isInstanceOfSatisfying(CustomException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_CHECK_DATE));
        verify(checkRepository, never()).insertIfAbsent(any(), any());
    }

    @Test
    void 목록_조회는_진행_중인_목표만_조회한다() {
        Target target = target(LocalDate.of(2026, 11, 1));
        when(targetRepository.findAllByUserIdAndEndDateIsNullOrderByIdDesc(USER_ID))
                .thenReturn(List.of(target));
        when(checkRepository.findCheckedTargetIds(List.of(TARGET_ID), TODAY))
                .thenReturn(Set.of(TARGET_ID));

        List<TargetResponse> res = service.getAll(USER_ID);

        assertThat(res).containsExactly(
                new TargetResponse(TARGET_ID, "목표", LocalDate.of(2026, 11, 1), true));
    }

    private static Target target(LocalDate startDate) {
        Target t = new Target(USER_ID, "목표", startDate);
        ReflectionTestUtils.setField(t, "id", TARGET_ID);
        return t;
    }
}
