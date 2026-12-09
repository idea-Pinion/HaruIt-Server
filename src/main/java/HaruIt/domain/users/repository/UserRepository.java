package HaruIt.domain.users.repository;

import HaruIt.domain.users.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    boolean existsByEmail(String email);
    Optional<User> findByEmail(String email);

    @Query(value = "select id from users where id = :userId for update", nativeQuery = true)
    Optional<Long> lockById(@Param("userId") Long userId);
}
