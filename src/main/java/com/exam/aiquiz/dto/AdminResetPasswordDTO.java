package com.exam.aiquiz.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminResetPasswordDTO {

    @NotBlank(message = "Mật khẩu mới không được để trống!")
    @Size(min = 6, max = 100, message = "Mật khẩu phải có ít nhất 6 ký tự!")
    private String newPassword;
}
