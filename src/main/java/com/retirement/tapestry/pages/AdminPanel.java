package com.retirement.tapestry.pages;

import com.retirement.model.AuditLog;
import com.retirement.model.Employee;
import com.retirement.model.Role;
import com.retirement.security.CustomUserDetails;
import com.retirement.service.AccountService;
import com.retirement.service.AuditService;
import com.retirement.service.EmployeeService;
import org.apache.tapestry5.annotations.Property;
import org.apache.tapestry5.ioc.annotations.Inject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;

/**
 * Admin panel page for managing employees and viewing system statistics.
 */
public class AdminPanel {

    @Inject
    private EmployeeService employeeService;

    @Inject
    private AccountService accountService;

    @Inject
    private AuditService auditService;

    @Property
    private List<Employee> employees;

    @Property
    private Employee employee; // For loop iteration

    @Property
    private BigDecimal totalAUM;

    @Property
    private BigDecimal totalVested;

    @Property
    private int activeEmployeeCount;

    @Property
    private Page<AuditLog> recentAuditLogs;

    @Property
    private AuditLog auditLog; // For loop iteration

    void setupRender() {
        employees = employeeService.getAllEmployees();
        totalAUM = accountService.getTotalAUM();
        totalVested = accountService.getTotalVestedBalance();
        activeEmployeeCount = employeeService.getAllActiveEmployees().size();
        recentAuditLogs = auditService.getRecentAuditLogs(PageRequest.of(0, 20));
    }

    /**
     * Check if current user is admin, redirect if not.
     */
    Object onActivate() {
        CustomUserDetails userDetails = getCurrentUser();
        if (userDetails == null) {
            return Login.class;
        }
        if (userDetails.getEmployee().getRole() != Role.ADMIN) {
            return EmployeeDashboard.class;
        }
        return null;
    }

    /**
     * Format employee status for display.
     */
    public String getEmployeeStatus(Employee emp) {
        return emp.isActive() ? "Active" : "Inactive";
    }

    private CustomUserDetails getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails) {
            return (CustomUserDetails) auth.getPrincipal();
        }
        return null;
    }
}
