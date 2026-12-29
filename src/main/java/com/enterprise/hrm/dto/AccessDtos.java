package com.enterprise.hrm.dto;

import com.enterprise.hrm.entity.enums.RoleName;
import com.enterprise.hrm.entity.enums.UserStatus;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.Set;

public class AccessDtos {

    public record PermissionResponse(
            Long id,
            String name,
            String description,
            String module
    ) {}

    public record RoleResponse(
            Long id,
            RoleName name,
            String description,
            Set<String> permissions
    ) {}

    public record UpdateRolePermissionsRequest(
            @NotNull Set<String> permissions
    ) {}

    public record UserAccountResponse(
            Long userId,
            Long employeeId,
            String employeeCode,
            String fullName,
            String email,
            UserStatus status,
            Instant lastLoginAt,
            Set<String> roles
    ) {}

    public record UpdateUserStatusRequest(
            @NotNull UserStatus status
    ) {}

    public record UpdateUserRolesRequest(
            @NotNull Set<RoleName> roles
    ) {}
}
