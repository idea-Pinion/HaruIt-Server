package HaruIt.domain.calendar.service;

import HaruIt.domain.calendar.dto.MonthlyCalendarResponse;
import HaruIt.domain.calendar.dto.MonthlyCalendarResponse.Day;
import HaruIt.domain.records.dto.DailyRecords;
import HaruIt.domain.records.service.RecordAggregator;
import HaruIt.domain.targets.entity.Target;
import HaruIt.domain.targets.entity.TargetCheck;
import HaruIt.domain.targets.repository.TargetCheckRepository;
import HaruIt.domain.targets.repository.TargetRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static java.util.stream.Collectors.counting;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toMap;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CalendarService {
    private final Clock clock;
    private final RecordAggregator recordAggregator;
    private final TargetRepository targetRepository;
    private final TargetCheckRepository targetCheckRepository;

    public MonthlyCalendarResponse getMonthly(Long userId, YearMonth month) {
        if (month == null)
            month = YearMonth.now(clock);
        LocalDate from = month.atDay(1);
        LocalDate to = month.atEndOfMonth();
        LocalDate today = LocalDate.now(clock);

        DailyRecords records = recordAggregator.aggregate(userId, from, to);

        List<Target> targets = targetRepository.findAllActiveBetween(userId, from, to);
        Map<Long, Target> targetById = targets.stream().collect(toMap(Target::getId, t -> t));
        Map<LocalDate, Long> checked = targets.isEmpty() ? Map.of()
                : targetCheckRepository
                .findAllByTargetIdInAndCheckDateBetween(targets.stream().map(Target::getId).toList(), from, to).stream()
                .filter(c -> targetById.get(c.getTargetId()).isActiveOn(c.getCheckDate()))
                .collect(groupingBy(TargetCheck::getCheckDate, counting()));

        List<Day> days = from.datesUntil(to.plusDays(1))
                .map(d -> {
                    boolean future = d.isAfter(today);
                    return new Day(
                            d,
                            records.sleepOn(d),
                            records.studyOn(d),
                            records.conditionOn(d),
                            records.caffeineOn(d),
                            future ? null : checked.getOrDefault(d, 0L).intValue(),
                            future ? null : (int) targets.stream().filter(t -> t.isActiveOn(d)).count());
                })
                .toList();

        return new MonthlyCalendarResponse(month, days);
    }
}
