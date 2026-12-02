package HaruIt.domain.targets.repository;

import HaruIt.domain.targets.entity.Target;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TargetRepository extends JpaRepository<Target, Long> {
    List<Target> findAllByUserIdAndEndDateIsNullOrderByIdDesc(Long userId);
    Optional<Target> findByIdAndUserIdAndEndDateIsNull(Long id, Long userId);
    Optional<Target> findByIdAndUserId(Long id, Long userId);

    @Query("""
    select t from Target t
    where t.userId = :userId and t.startDate <= :to
      and (t.endDate is null or t.endDate > :from)
    order by t.id asc
    """)
    List<Target> findAllActiveBetween(@Param("userId") Long userId,
                                      @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Target t where t.userId = :userId")
    void deleteAllByUserId(@Param("userId") Long userId);
}
