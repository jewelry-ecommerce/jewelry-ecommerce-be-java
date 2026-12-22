package com.pk.core.model.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Kết quả xác thực OTP quên mật khẩu: token dùng một lần để đặt mật khẩu mới. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResetPasswordVerificationDto {

    private boolean success;

    private String resetToken;

    private long expiresInSeconds;
}
