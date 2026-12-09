package HaruIt.domain.users.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "users",
        uniqueConstraints = @UniqueConstraint(name = "uk_users_email", columnNames = "email"))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false, length = 20)
    private String nickname;

    // 선택 입력. 청소년 하루 카페인 권고량 계산에만 사용
    @Column(name = "weight_kg")
    private Integer weightKg;

    @Embedded
    private SleepSetting sleepSetting = new SleepSetting();

    @Embedded
    private NotificationSetting notificationSetting = new NotificationSetting();

    public User(String email, String password, String nickname) {
        this.email = email;
        this.password = password;
        this.nickname = nickname;
    }

    public void updateNickname(String nickname) {
        if (nickname != null) this.nickname = nickname;
    }

    public void updateWeight(Integer weightKg) {
        if (weightKg != null) this.weightKg = weightKg;
    }

    public void clearWeight() {
        this.weightKg = null;
    }

    public void changePassword(String encodedPassword) {
        this.password = encodedPassword;
    }
}
