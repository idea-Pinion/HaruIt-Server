package HaruIt.domain.records.repository;

import HaruIt.domain.records.entity.Study;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface StudyRepository extends JpaRepository<Study, Long> {
    Optional<Study> findByIdAndUserId(Long id, Long userId);
    List<Study> findAllByUserIdAndStudyDateBetweenOrderByStudyDateAscIdAsc(Long userId, LocalDate from, LocalDate to);

    @Modifying(flushAutomatically = true)
    @Query("delete from Study s where s.userId = :userId")
    void deleteAllByUserId(@Param("userId") Long userId);

    @Query("""
            select coalesce(sum(s.minutes), 0) from Study s
            where s.userId = :userId and s.studyDate = :date
              and (:excludeId is null or s.id <> :excludeId)
            """)
    int sumMinutes(@Param("userId") Long userId,
                   @Param("date") LocalDate date,
                   @Param("excludeId") Long excludeId);

    @Query(value = "select id from users where id = :userId for update", nativeQuery = true)
    Optional<Long> lockUserForDailyLimit(@Param("userId") Long userId);
}
