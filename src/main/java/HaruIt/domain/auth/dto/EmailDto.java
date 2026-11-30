package HaruIt.domain.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class EmailDto {

    @NotBlank
    @Email
    private String email;

    @NotBlank
    @Pattern(regexp = "signup|reset", message = "purpose는 signup 또는 reset이어야 합니다.")
    private String purpose;

    @Pattern(regexp = "\\d{6}", message = "인증번호는 숫자 6자리여야 합니다.")
    private String code;

    public String getEmail() {
        return email;
    }

    public String getPurpose() {
        return purpose;
    }

    public String getCode() {
        return code;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setPurpose(String purpose) {
        this.purpose = purpose;
    }

    public void setCode(String code) {
        this.code = code;
    }
}