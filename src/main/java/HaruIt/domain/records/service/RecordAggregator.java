package HaruIt.domain.records.service;

import HaruIt.domain.records.dto.DailyRecords;
import HaruIt.domain.records.entity.CaffeineIntake;
import HaruIt.domain.records.entity.Condition;
import HaruIt.domain.records.entity.Sleep;
import HaruIt.domain.records.entity.Study;
import HaruIt.domain.records.repository.CaffeineIntakeRepository;
import HaruIt.domain.records.repository.ConditionRepository;
import HaruIt.domain.records.repository.SleepRepository;
import HaruIt.domain.records.repository.StudyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Map;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.summingInt;
import static java.util.stream.Collectors.toMap;

@Component
@RequiredArgsConstructor
public class RecordAggregator {
    private final SleepRepository sleepRepository;
    private final StudyRepository studyRepository;
    private final ConditionRepository conditionRepository;
    private final CaffeineIntakeRepository caffeineIntakeRepository;

    public DailyRecords aggregate(Long userId, LocalDate from, LocalDate to) {
        Map<LocalDate, Integer> sleep = sleepRepository
                .findAllByUserIdAndSleepDateBetweenOrderByBedTimeAsc(userId, from, to).stream()
                .collect(groupingBy(Sleep::getSleepDate, summingInt(s -> (int) s.getSleepMinutes())));

        Map<LocalDate, Integer> study = studyRepository
                .findAllByUserIdAndStudyDateBetweenOrderByStudyDateAscIdAsc(userId, from, to).stream()
                .collect(groupingBy(Study::getStudyDate, summingInt(Study::getMinutes)));

        Map<LocalDate, Integer> condition = conditionRepository
                .findAllByUserIdAndRecordDateBetweenOrderByRecordDateAsc(userId, from, to).stream()
                .collect(toMap(Condition::getRecordDate, Condition::getScore));

        Map<LocalDate, Integer> caffeine = caffeineIntakeRepository
                .findAllByUserIdAndIntakeAtGreaterThanEqualAndIntakeAtLessThanOrderByIntakeAtAsc(
                        userId, from.atStartOfDay(), to.plusDays(1).atStartOfDay()).stream()
                .collect(groupingBy(i -> i.getIntakeAt().toLocalDate(), summingInt(CaffeineIntake::getCaffeineMg)));

        return new DailyRecords(sleep, study, condition, caffeine);
    }
}
