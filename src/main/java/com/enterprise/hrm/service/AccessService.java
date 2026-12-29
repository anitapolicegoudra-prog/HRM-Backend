package com.enterprise.hrm.service;

import com.enterprise.hrm.dto.AccessDtos.*;
import com.enterprise.hrm.entity.Permission;
import com.enterprise.hrm.entity.Role;
import com.enterprise.hrm.entity.UserAccount;
import com.enterprise.hrm.entity.enums.RoleName;
import com.enterprise.hrm.entity.enums.UserStatus;
import com.enterprise.hrm.exception.BadRequestException;
import com.enterprise.hrm.exception.ForbiddenException;
import com.enterprise.hrm.exception.ResourceNotFoundException;
import com.enterprise.hrm.repository.PermissionRepository;
import com.enterprise.hrm.repository.RoleRepository;
import com.enterprise.hrm.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AccessService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserAccountRepository userAccountRepository;

    public AccessService(
            RoleRepository roleRepository,
            PermissionRepository permissionRepository,
            UserAccountRepository userAccountRepository) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.userAccountRepository = userAccountRepository;
    }

    @Transactional(readOnly = true)
    public List<PermissionResponse> getAllPermissions() {
        return permissionRepository.findAll().stream()
                .map(p -> new PermissionResponse(p.getId(), p.getName(), p.getDescription(), p.getModule()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> getAllRoles() {
        return roleRepository.findAll().stream().map(this::toRoleResponse).toList();
    }

    @Transactional
    public RoleResponse updateRolePermissions(Long roleId, UpdateRolePermissionsRequest req) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found."));
        if (role.getName() == RoleName.SUPER_ADMIN) {
            throw new ForbiddenException("SUPER_ADMIN permissions cannot be modified.");
        }
        Set<Permission> perms = new HashSet<>();
        for (String permName : req.permissions()) {
            Permission p = permissionRepository.findByName(permName)
                    .orElseThrow(() -> new BadRequestException("Unknown permission: " + permName));
            perms.add(p);
        }
        role.setPermissions(perms);
        return toRoleResponse(roleRepository.save(role));
    }

    @Transactional(readOnly = true)
    public List<UserAccountResponse> getAllUsers() {
        return userAccountRepository.findAll().stream().map(this::toUserResponse).toList();
    }

    @Transactional
    public UserAccountResponse updateUserStatus(Long userId, UpdateUserStatusRequest req) {
        UserAccount user = userAccountRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        if (req.status() == UserStatus.INVITED) {
            throw new BadRequestException("Cannot revert user account to INVITED status.");
        }
        user.setStatus(req.status());
        if (req.status() == UserStatus.INACTIVE || req.status() == UserStatus.LOCKED) {
            user.setTokenVersion(user.getTokenVersion() + 1); // Invalidate all active sessions
        }
        return toUserResponse(userAccountRepository.save(user));
    }

    @Transactional
    public UserAccountResponse updateUserRoles(Long userId, UpdateUserRolesRequest req) {
        if (req.roles().contains(RoleName.SUPER_ADMIN)) {
            throw new ForbiddenException("SUPER_ADMIN role cannot be assigned through ordinary role management.");
        }
        if (req.roles().isEmpty()) {
            throw new BadRequestException("At least one role must be assigned.");
        }
        UserAccount user = userAccountRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        boolean currentlySuperAdmin = user.getRoles().stream()
                .anyMatch(r -> r.getName() == RoleName.SUPER_ADMIN);
        if (currentlySuperAdmin) {
            throw new ForbiddenException("SUPER_ADMIN user roles cannot be modified here.");
        }

        Set<Role> newRoles = new HashSet<>();
        for (RoleName rn : req.roles()) {
            Role role = roleRepository.findByName(rn)
                    .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + rn));
            newRoles.add(role);
        }
        user.setRoles(newRoles);
        user.setTokenVersion(user.getTokenVersion() + 1);
        return toUserResponse(userAccountRepository.save(user));
    }

    private RoleResponse toRoleResponse(Role r) {
        return new RoleResponse(
                r.getId(), r.getName(), r.getDescription(),
                r.getPermissions().stream().map(Permission::getName).collect(Collectors.toSet())
        );
    }

    private UserAccountResponse toUserResponse(UserAccount u) {
        return new UserAccountResponse(
                u.getId(),
                u.getEmployee().getId(),
                u.getEmployee().getEmployeeCode(),
                u.getEmployee().getFullName(),
                u.getEmail(),
                u.getStatus(),
                u.getLastLoginAt(),
                u.getRoles().stream().map(r -> r.getName().name()).collect(Collectors.toSet())
        );
    }
}
