package HaruIt.domain.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PasswordResetRequestDto {

    @NotBlank
    @Size(min = 8, max = 72)
    private String newPassword;

    @NotBlank
    private String resetToken;

    public String getResetToken() {
        return resetToken;
    }
}