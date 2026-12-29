package com.enterprise.hrm.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Set;

public class AuthDtos {

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record AuthUserResponse(
            Long userId,
            Long employeeId,
            String employeeCode,
            String fullName,
            String email,
            String status,
            Instant lastLoginAt,
            Set<String> roles,
            Set<String> permissions,
            String token
    ) {}

    public record ActivateAccountRequest(
            @NotBlank String token,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotBlank String confirmPassword
    ) {}

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8, max = 100) String newPassword,
            @NotBlank String confirmPassword
    ) {}

    public record ForgotPasswordRequest(
            @NotBlank @Email String email
    ) {}

    public record ResetPasswordRequest(
            @NotBlank String token,
            @NotBlank @Size(min = 8, max = 100) String newPassword,
            @NotBlank String confirmPassword
    ) {}

    public record InvitationValidationResponse(
            boolean valid,
            String email,
            String fullName,
            String employeeCode,
            String message
    ) {}
}
