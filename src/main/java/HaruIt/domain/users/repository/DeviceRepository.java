package HaruIt.domain.users.repository;

import HaruIt.domain.users.entity.Device;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface DeviceRepository extends JpaRepository<Device, Long> {
    Optional<Device> findByToken(String token);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Device d where d.token = :token and d.user.id = :userId")
    int deleteByTokenAndUserId(@Param("token") String token, @Param("userId") Long userId);

    @Modifying(flushAutomatically = true)
    @Query("delete from Device d where d.user.id = :userId")
    void deleteAllByUserId(@Param("userId") Long userId);

    // native upsert는 영속성 컨텍스트를 거치지 않으므로, 이미 로딩된 Device가 stale해지지 않도록 clear 필요
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            insert into device (user_id, token, platform, last_seen_at, created_at, updated_at)
            values (:userId, :token, :platform, :now, :now, :now) as new
            on duplicate key update
                user_id = new.user_id,
                platform = new.platform,
                last_seen_at = new.last_seen_at,
                updated_at = new.updated_at
            """, nativeQuery = true)
    void upsert(@Param("userId") Long userId,
                @Param("token") String token,
                @Param("platform") String platform,
                @Param("now") LocalDateTime now);
}
