package com.orderme.dto;

import com.orderme.model.AccountStatus;
import com.orderme.model.UserRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    private Long id;
    private String fullName;
    private String email;
    private String phoneNumber;
    private UserRole userRole;
    private String profileImageUrl;
    private Boolean emailVerified;
    private Boolean phoneVerified;
    private AccountStatus accountStatus;
    private LocalDateTime createdAt;
}
