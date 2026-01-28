package com.retirement.security;

import com.retirement.model.AuditAction;
import com.retirement.service.AuditService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Custom authentication success handler for audit logging.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AuthenticationSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private final AuditService auditService;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        log.info("User logged in successfully: {}", userDetails.getUsername());

        // Log the login action
        auditService.logAction(
                AuditAction.LOGIN,
                "Employee",
                userDetails.getId(),
                userDetails.getId(),
                userDetails.getUsername(),
                "User logged in from IP: " + request.getRemoteAddr(),
                request.getRemoteAddr()
        );

        super.onAuthenticationSuccess(request, response, authentication);
    }
}
