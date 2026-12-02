package HaruIt.domain.records.repository;

import HaruIt.domain.records.entity.Condition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ConditionRepository extends JpaRepository<Condition, Long> {
    Optional<Condition> findByIdAndUserId(Long id, Long userId);
    boolean existsByUserIdAndRecordDate(Long userId, LocalDate recordDate);
    List<Condition> findAllByUserIdAndRecordDateBetweenOrderByRecordDateAsc(Long userId, LocalDate from, LocalDate to);
    Optional<Condition> findByUserIdAndRecordDate(Long userId, LocalDate recordDate);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Condition c where c.userId = :userId")
    void deleteAllByUserId(@Param("userId") Long userId);
}
