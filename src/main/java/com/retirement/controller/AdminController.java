package com.retirement.controller;

import com.retirement.controller.dto.AccountSummaryDTO;
import com.retirement.controller.dto.EmployeeDTO;
import com.retirement.model.Account;
import com.retirement.model.AuditLog;
import com.retirement.model.Employee;
import com.retirement.security.CustomUserDetails;
import com.retirement.service.AccountService;
import com.retirement.service.AuditService;
import com.retirement.service.EmployeeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST controller for admin operations.
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Slf4j
public class AdminController {

    private final EmployeeService employeeService;
    private final AccountService accountService;
    private final AuditService auditService;

    /**
     * Get all employees.
     */
    @GetMapping("/employees")
    public ResponseEntity<List<EmployeeDTO>> getAllEmployees() {
        List<EmployeeDTO> employees = employeeService.getAllEmployees()
                .stream()
                .map(EmployeeDTO::from)
                .toList();

        return ResponseEntity.ok(employees);
    }

    /**
     * Get active employees only.
     */
    @GetMapping("/employees/active")
    public ResponseEntity<List<EmployeeDTO>> getActiveEmployees() {
        List<EmployeeDTO> employees = employeeService.getAllActiveEmployees()
                .stream()
                .map(EmployeeDTO::from)
                .toList();

        return ResponseEntity.ok(employees);
    }

    /**
     * Search employees by name.
     */
    @GetMapping("/employees/search")
    public ResponseEntity<List<EmployeeDTO>> searchEmployees(@RequestParam String name) {
        List<EmployeeDTO> employees = employeeService.searchByName(name)
                .stream()
                .map(EmployeeDTO::from)
                .toList();

        return ResponseEntity.ok(employees);
    }

    /**
     * Get employee by ID.
     */
    @GetMapping("/employees/{id}")
    public ResponseEntity<EmployeeDTO> getEmployeeById(@PathVariable Long id) {
        Employee employee = employeeService.findById(id);
        return ResponseEntity.ok(EmployeeDTO.from(employee));
    }

    /**
     * Update employee salary.
     */
    @PutMapping("/employees/{id}/salary")
    public ResponseEntity<EmployeeDTO> updateEmployeeSalary(
            @PathVariable Long id,
            @RequestParam BigDecimal salary,
            @AuthenticationPrincipal CustomUserDetails adminDetails) {

        Employee employee = employeeService.updateSalary(
                id, salary, adminDetails.getId(), adminDetails.getUsername()
        );

        return ResponseEntity.ok(EmployeeDTO.from(employee));
    }

    /**
     * Deactivate an employee.
     */
    @PostMapping("/employees/{id}/deactivate")
    public ResponseEntity<Void> deactivateEmployee(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails adminDetails) {

        employeeService.deactivateEmployee(id, adminDetails.getId(), adminDetails.getUsername());
        return ResponseEntity.noContent().build();
    }

    /**
     * Get all accounts summary.
     */
    @GetMapping("/accounts")
    public ResponseEntity<List<AccountSummaryDTO>> getAllAccounts() {
        List<Account> accounts = accountService.getAccountsByVestingRange(0, 100);
        List<AccountSummaryDTO> summaries = accounts.stream()
                .map(AccountSummaryDTO::from)
                .toList();

        return ResponseEntity.ok(summaries);
    }

    /**
     * Get plan statistics.
     */
    @GetMapping("/statistics")
    public ResponseEntity<Map<String, Object>> getPlanStatistics() {
        Map<String, Object> stats = new HashMap<>();

        stats.put("totalAUM", accountService.getTotalAUM());
        stats.put("totalVestedBalance", accountService.getTotalVestedBalance());
        stats.put("totalEmployees", employeeService.getAllEmployees().size());
        stats.put("activeEmployees", employeeService.getAllActiveEmployees().size());

        return ResponseEntity.ok(stats);
    }

    /**
     * Get audit logs with pagination.
     */
    @GetMapping("/audit")
    public ResponseEntity<Page<AuditLog>> getAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(page, size);
        Page<AuditLog> auditLogs = auditService.getRecentAuditLogs(pageable);

        return ResponseEntity.ok(auditLogs);
    }

    /**
     * Get audit logs for a specific employee.
     */
    @GetMapping("/audit/employee/{employeeId}")
    public ResponseEntity<List<AuditLog>> getAuditLogsByEmployee(@PathVariable Long employeeId) {
        List<AuditLog> auditLogs = auditService.getAuditLogsByUser(employeeId);
        return ResponseEntity.ok(auditLogs);
    }

    /**
     * Search audit logs.
     */
    @GetMapping("/audit/search")
    public ResponseEntity<List<AuditLog>> searchAuditLogs(@RequestParam String keyword) {
        List<AuditLog> auditLogs = auditService.searchAuditLogs(keyword);
        return ResponseEntity.ok(auditLogs);
    }

    /**
     * Trigger vesting update for all employees.
     */
    @PostMapping("/update-all-vesting")
    public ResponseEntity<String> updateAllVesting() {
        accountService.updateAllVesting();
        return ResponseEntity.ok("Vesting update triggered for all employees");
    }

    /**
     * Trigger balance recalculation for all accounts.
     */
    @PostMapping("/recalculate-balances")
    public ResponseEntity<String> recalculateBalances() {
        accountService.recalculateAllBalancesAsync();
        return ResponseEntity.ok("Balance recalculation started in background");
    }
}
