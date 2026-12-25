package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.RoleName;
import com.exam.aiquiz.enums.UserStatus;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponseDTO {
    private Long id;
    private String username;
    private String fullName;
    private String email;
    private RoleName roleName;
    private String roleDescription;
    private UserStatus status;
    private LocalDateTime createdAt;
}
