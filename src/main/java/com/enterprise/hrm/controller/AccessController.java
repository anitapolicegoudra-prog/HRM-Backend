package com.enterprise.hrm.controller;

import com.enterprise.hrm.dto.AccessDtos.*;
import com.enterprise.hrm.service.AccessService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/access")
public class AccessController {

    private final AccessService accessService;

    public AccessController(AccessService accessService) {
        this.accessService = accessService;
    }

    @GetMapping("/permissions")
    @PreAuthorize("hasAuthority('ROLE_VIEW')")
    public ResponseEntity<List<PermissionResponse>> listPermissions() {
        return ResponseEntity.ok(accessService.getAllPermissions());
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('ROLE_VIEW')")
    public ResponseEntity<List<RoleResponse>> listRoles() {
        return ResponseEntity.ok(accessService.getAllRoles());
    }

    @PutMapping("/roles/{roleId}/permissions")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public ResponseEntity<RoleResponse> updateRolePermissions(
            @PathVariable Long roleId,
            @Valid @RequestBody UpdateRolePermissionsRequest request) {
        return ResponseEntity.ok(accessService.updateRolePermissions(roleId, request));
    }

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('USER_VIEW')")
    public ResponseEntity<List<UserAccountResponse>> listUsers() {
        return ResponseEntity.ok(accessService.getAllUsers());
    }

    @PatchMapping("/users/{userId}/status")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public ResponseEntity<UserAccountResponse> updateUserStatus(
            @PathVariable Long userId,
            @Valid @RequestBody UpdateUserStatusRequest request) {
        return ResponseEntity.ok(accessService.updateUserStatus(userId, request));
    }

    @PutMapping("/users/{userId}/roles")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public ResponseEntity<UserAccountResponse> updateUserRoles(
            @PathVariable Long userId,
            @Valid @RequestBody UpdateUserRolesRequest request) {
        return ResponseEntity.ok(accessService.updateUserRoles(userId, request));
    }
}
