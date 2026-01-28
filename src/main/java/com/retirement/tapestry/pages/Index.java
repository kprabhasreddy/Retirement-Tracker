package com.retirement.tapestry.pages;

import com.retirement.security.CustomUserDetails;
import org.apache.tapestry5.annotations.Property;
import org.apache.tapestry5.ioc.annotations.Inject;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Index/landing page.
 * Redirects authenticated users to dashboard.
 */
public class Index {

    @Property
    private String welcomeMessage;

    void setupRender() {
        welcomeMessage = "Welcome to the Employee Retirement Contribution Tracker";
    }

    /**
     * Check if user is authenticated and redirect to dashboard.
     */
    Object onActivate() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() &&
                auth.getPrincipal() instanceof CustomUserDetails) {
            return EmployeeDashboard.class;
        }
        return null;
    }
}
