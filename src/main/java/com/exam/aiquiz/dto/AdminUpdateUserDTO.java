package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.RoleName;
import com.exam.aiquiz.enums.UserStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminUpdateUserDTO {

    private Long id;

    private String username; // Read-only on edit

    @NotBlank(message = "Họ và tên không được để trống!")
    @Size(max = 100, message = "Họ và tên tối đa 100 ký tự!")
    private String fullName;

    @NotBlank(message = "Email không được để trống!")
    @Email(message = "Email không đúng định dạng!")
    @Size(max = 100, message = "Email tối đa 100 ký tự!")
    private String email;

    @NotNull(message = "Vui lòng chọn vai trò người dùng!")
    private RoleName roleName;

    @NotNull(message = "Vui lòng chọn trạng thái tài khoản!")
    private UserStatus status;
}
