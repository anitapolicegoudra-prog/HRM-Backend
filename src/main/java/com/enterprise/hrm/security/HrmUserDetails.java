package com.enterprise.hrm.security;

import com.enterprise.hrm.entity.Permission;
import com.enterprise.hrm.entity.Role;
import com.enterprise.hrm.entity.UserAccount;
import com.enterprise.hrm.entity.enums.UserStatus;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

public class HrmUserDetails implements UserDetails {

    private final Long userId;
    private final Long employeeId;
    private final String email;
    private final String passwordHash;
    private final UserStatus status;
    private final Long tokenVersion;
    private final Set<String> roleNames;
    private final Set<String> permissionNames;
    private final Collection<? extends GrantedAuthority> authorities;

    public HrmUserDetails(UserAccount user) {
        this.userId = user.getId();
        this.employeeId = user.getEmployee().getId();
        this.email = user.getEmail();
        this.passwordHash = user.getPasswordHash();
        this.status = user.getStatus();
        this.tokenVersion = user.getTokenVersion();

        Set<GrantedAuthority> auths = new HashSet<>();
        Set<String> rNames = new HashSet<>();
        Set<String> pNames = new HashSet<>();

        for (Role role : user.getRoles()) {
            String roleName = role.getName().name();
            rNames.add(roleName);
            auths.add(new SimpleGrantedAuthority("ROLE_" + roleName));
            for (Permission perm : role.getPermissions()) {
                pNames.add(perm.getName());
                auths.add(new SimpleGrantedAuthority(perm.getName()));
            }
        }

        this.roleNames = rNames;
        this.permissionNames = pNames;
        this.authorities = auths;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public UserStatus getStatus() {
        return status;
    }

    public Long getTokenVersion() {
        return tokenVersion;
    }

    public Set<String> getRoleNames() {
        return roleNames;
    }

    public Set<String> getPermissionNames() {
        return permissionNames;
    }

    public boolean hasPermission(String permission) {
        return permissionNames.contains(permission);
    }

    public boolean hasRole(String role) {
        return roleNames.contains(role);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return status != UserStatus.LOCKED;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return status == UserStatus.ACTIVE;
    }
}
