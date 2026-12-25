package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.RoleName;
import com.exam.aiquiz.enums.UserStatus;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserFilterDTO {
    private RoleName roleName;
    private UserStatus status;
    private String keyword;
}
