package com.retirement.service;

import com.retirement.exception.EmployeeNotFoundException;
import com.retirement.model.*;
import com.retirement.repository.AccountRepository;
import com.retirement.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Service for employee management operations.
 * Handles registration, profile updates, and employee queries.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    /**
     * Register a new employee.
     *
     * @param username unique username
     * @param password raw password (will be hashed)
     * @param email unique email address
     * @param firstName first name
     * @param lastName last name
     * @param salary annual salary
     * @param hireDate date of hire
     * @return the created employee
     */
    @Transactional
    public Employee registerEmployee(String username, String password, String email,
                                     String firstName, String lastName,
                                     BigDecimal salary, LocalDate hireDate) {
        log.info("Registering new employee: {}", username);

        // Validate uniqueness
        if (employeeRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("Username already exists: " + username);
        }
        if (employeeRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already exists: " + email);
        }

        // Create employee
        Employee employee = Employee.builder()
                .username(username)
                .passwordHash(passwordEncoder.encode(password))
                .email(email)
                .firstName(firstName)
                .lastName(lastName)
                .salary(salary)
                .hireDate(hireDate)
                .role(Role.EMPLOYEE)
                .active(true)
                .build();

        employee = employeeRepository.save(employee);

        // Create associated account
        Account account = Account.builder()
                .employee(employee)
                .totalBalance(BigDecimal.ZERO)
                .employeeContributions(BigDecimal.ZERO)
                .employerMatch(BigDecimal.ZERO)
                .vestedBalance(BigDecimal.ZERO)
                .vestingPercentage(0)
                .ytdContributions(BigDecimal.ZERO)
                .ytdEmployerMatch(BigDecimal.ZERO)
                .build();

        accountRepository.save(account);
        employee.setAccount(account);

        // Audit log
        auditService.logAction(
                AuditAction.CREATE,
                "Employee",
                employee.getId(),
                employee.getId(),
                username,
                "New employee registered"
        );

        log.info("Employee registered successfully: {} (ID: {})", username, employee.getId());
        return employee;
    }

    /**
     * Create an admin user.
     */
    @Transactional
    public Employee createAdmin(String username, String password, String email,
                                String firstName, String lastName) {
        Employee admin = registerEmployee(
                username, password, email, firstName, lastName,
                BigDecimal.ZERO, LocalDate.now()
        );
        admin.setRole(Role.ADMIN);
        return employeeRepository.save(admin);
    }

    /**
     * Find employee by ID.
     */
    @Transactional(readOnly = true)
    public Employee findById(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new EmployeeNotFoundException(id));
    }

    /**
     * Find employee by username.
     */
    @Transactional(readOnly = true)
    public Optional<Employee> findByUsername(String username) {
        return employeeRepository.findByUsername(username);
    }

    /**
     * Get all active employees.
     */
    @Transactional(readOnly = true)
    public List<Employee> getAllActiveEmployees() {
        return employeeRepository.findByActiveTrue();
    }

    /**
     * Get all employees (admin function).
     */
    @Transactional(readOnly = true)
    public List<Employee> getAllEmployees() {
        return employeeRepository.findAll();
    }

    /**
     * Update employee profile.
     */
    @Transactional
    public Employee updateProfile(Long employeeId, String email, String firstName,
                                  String lastName, LocalDate dateOfBirth) {
        Employee employee = findById(employeeId);

        String previousEmail = employee.getEmail();

        if (email != null && !email.equals(employee.getEmail())) {
            if (employeeRepository.existsByEmail(email)) {
                throw new IllegalArgumentException("Email already in use: " + email);
            }
            employee.setEmail(email);
        }

        if (firstName != null) {
            employee.setFirstName(firstName);
        }
        if (lastName != null) {
            employee.setLastName(lastName);
        }
        if (dateOfBirth != null) {
            employee.setDateOfBirth(dateOfBirth);
        }

        employee = employeeRepository.save(employee);

        auditService.logActionWithValues(
                AuditAction.UPDATE,
                "Employee",
                employeeId,
                employeeId,
                employee.getUsername(),
                "Profile updated",
                "email: " + previousEmail,
                "email: " + employee.getEmail()
        );

        log.info("Employee profile updated: {}", employee.getUsername());
        return employee;
    }

    /**
     * Update employee salary (admin function).
     */
    @Transactional
    public Employee updateSalary(Long employeeId, BigDecimal newSalary, Long adminId, String adminUsername) {
        Employee employee = findById(employeeId);
        BigDecimal previousSalary = employee.getSalary();

        employee.setSalary(newSalary);
        employee = employeeRepository.save(employee);

        auditService.logActionWithValues(
                AuditAction.UPDATE,
                "Employee",
                employeeId,
                adminId,
                adminUsername,
                "Salary updated for " + employee.getUsername(),
                previousSalary.toString(),
                newSalary.toString()
        );

        log.info("Salary updated for employee {}: {} -> {}", employee.getUsername(), previousSalary, newSalary);
        return employee;
    }

    /**
     * Change employee password.
     */
    @Transactional
    public void changePassword(Long employeeId, String currentPassword, String newPassword) {
        Employee employee = findById(employeeId);

        if (!passwordEncoder.matches(currentPassword, employee.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect");
        }

        employee.setPasswordHash(passwordEncoder.encode(newPassword));
        employeeRepository.save(employee);

        auditService.logAction(
                AuditAction.PASSWORD_CHANGED,
                "Employee",
                employeeId,
                employeeId,
                employee.getUsername(),
                "Password changed"
        );

        log.info("Password changed for employee: {}", employee.getUsername());
    }

    /**
     * Deactivate an employee (admin function).
     */
    @Transactional
    public void deactivateEmployee(Long employeeId, Long adminId, String adminUsername) {
        Employee employee = findById(employeeId);
        employee.setActive(false);
        employeeRepository.save(employee);

        auditService.logAction(
                AuditAction.UPDATE,
                "Employee",
                employeeId,
                adminId,
                adminUsername,
                "Employee deactivated: " + employee.getUsername()
        );

        log.info("Employee deactivated: {}", employee.getUsername());
    }

    /**
     * Search employees by name.
     */
    @Transactional(readOnly = true)
    public List<Employee> searchByName(String name) {
        return employeeRepository.searchByName(name);
    }

    /**
     * Check if username exists.
     */
    @Transactional(readOnly = true)
    public boolean usernameExists(String username) {
        return employeeRepository.existsByUsername(username);
    }

    /**
     * Check if email exists.
     */
    @Transactional(readOnly = true)
    public boolean emailExists(String email) {
        return employeeRepository.existsByEmail(email);
    }
}
