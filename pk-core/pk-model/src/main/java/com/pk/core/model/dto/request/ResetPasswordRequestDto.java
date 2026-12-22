package com.pk.core.model.dto.request;

import com.pk.core.common.util.PhoneUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** POST /storefront/auth/reset-password. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResetPasswordRequestDto {

    /** Dùng cùng otp khi đặt lại mật khẩu trong một bước. Bỏ trống nếu gửi resetToken. */
    @Pattern(regexp = PhoneUtil.INPUT_REGEX, message = "Số điện thoại không hợp lệ")
    private String phone;

    @Pattern(regexp = "^[0-9]{6}$", message = "Mã OTP gồm 6 chữ số")
    private String otp;

    /** Token nhận được sau khi xác thực OTP quên mật khẩu. */
    private String resetToken;

    @NotBlank
    @Size(min = 8, max = 72, message = "Mật khẩu phải từ 8 đến 72 ký tự")
    private String newPassword;

    public ResetPasswordRequestDto(String phone, String otp, String newPassword) {
        this.phone = phone;
        this.otp = otp;
        this.newPassword = newPassword;
    }
}
