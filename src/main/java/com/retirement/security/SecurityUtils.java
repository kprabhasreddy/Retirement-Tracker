package com.retirement.security;

import com.retirement.model.Employee;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/**
 * Utility class for security-related operations.
 * Provides easy access to current user information.
 */
public final class SecurityUtils {

    private SecurityUtils() {
        // Utility class - prevent instantiation
    }

    /**
     * Get the current authenticated user's details.
     */
    public static Optional<CustomUserDetails> getCurrentUserDetails() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }

        Object principal = authentication.getPrincipal();

        if (principal instanceof CustomUserDetails) {
            return Optional.of((CustomUserDetails) principal);
        }

        return Optional.empty();
    }

    /**
     * Get the current authenticated employee.
     */
    public static Optional<Employee> getCurrentEmployee() {
        return getCurrentUserDetails().map(CustomUserDetails::getEmployee);
    }

    /**
     * Get the current authenticated user's ID.
     */
    public static Optional<Long> getCurrentUserId() {
        return getCurrentUserDetails().map(CustomUserDetails::getId);
    }

    /**
     * Get the current authenticated username.
     */
    public static Optional<String> getCurrentUsername() {
        return getCurrentUserDetails().map(CustomUserDetails::getUsername);
    }

    /**
     * Check if the current user is an admin.
     */
    public static boolean isCurrentUserAdmin() {
        return getCurrentUserDetails()
                .map(CustomUserDetails::isAdmin)
                .orElse(false);
    }

    /**
     * Check if the current user has a specific role.
     */
    public static boolean hasRole(String role) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        String roleToCheck = role.startsWith("ROLE_") ? role : "ROLE_" + role;
        return authentication.getAuthorities().stream()
                .anyMatch(auth -> auth.getAuthority().equals(roleToCheck));
    }

    /**
     * Check if the current user can access a specific employee's data.
     * Admins can access all data; employees can only access their own.
     */
    public static boolean canAccessEmployee(Long employeeId) {
        return isCurrentUserAdmin() ||
               getCurrentUserId().map(id -> id.equals(employeeId)).orElse(false);
    }
}
