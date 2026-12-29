package com.enterprise.hrm.security;

import com.enterprise.hrm.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static HrmUserDetails getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof HrmUserDetails details)) {
            throw new UnauthorizedException("User is not authenticated.");
        }
        return details;
    }

    public static Long getCurrentEmployeeId() {
        return getCurrentUser().getEmployeeId();
    }

    public static boolean hasPermission(String permission) {
        return getCurrentUser().hasPermission(permission);
    }

    public static boolean hasRole(String role) {
        return getCurrentUser().hasRole(role);
    }
}
