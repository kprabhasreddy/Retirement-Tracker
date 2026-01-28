package com.retirement.batch;

import com.retirement.model.Account;
import com.retirement.model.AuditAction;
import com.retirement.model.Employee;
import com.retirement.model.Role;
import com.retirement.repository.AccountRepository;
import com.retirement.repository.EmployeeRepository;
import com.retirement.service.AuditService;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Service for handling CSV file imports.
 * Provides a simpler alternative to Spring Batch for smaller imports.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CsvImportService {

    private final EmployeeRepository employeeRepository;
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /**
     * Import result record.
     */
    public record ImportResult(int totalRows, int successCount, int skipCount, int errorCount, String message) {}

    /**
     * Import employees from a CSV file.
     * Expected columns: username, password, email, firstName, lastName, salary, hireDate, dateOfBirth
     */
    @Transactional
    public ImportResult importEmployeesFromCsv(MultipartFile file, Long adminId, String adminUsername) {
        log.info("Starting CSV import: {}", file.getOriginalFilename());

        int totalRows = 0;
        int successCount = 0;
        int skipCount = 0;
        int errorCount = 0;

        try (CSVReader reader = new CSVReader(new InputStreamReader(file.getInputStream()))) {
            // Skip header
            String[] header = reader.readNext();
            if (header == null) {
                return new ImportResult(0, 0, 0, 0, "Empty file");
            }

            String[] row;
            while ((row = reader.readNext()) != null) {
                totalRows++;

                try {
                    Employee employee = processRow(row);
                    if (employee != null) {
                        // Save employee
                        employee = employeeRepository.save(employee);

                        // Create account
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

                        successCount++;
                        log.debug("Imported employee: {}", employee.getUsername());
                    } else {
                        skipCount++;
                    }
                } catch (Exception e) {
                    errorCount++;
                    log.error("Error processing row {}: {}", totalRows, e.getMessage());
                }
            }

        } catch (IOException | CsvValidationException e) {
            log.error("Failed to read CSV file", e);
            return new ImportResult(totalRows, successCount, skipCount, errorCount,
                    "Failed to read file: " + e.getMessage());
        }

        // Audit log
        auditService.logAction(
                AuditAction.CSV_IMPORT,
                "Employee",
                null,
                adminId,
                adminUsername,
                String.format("CSV import completed: %d success, %d skipped, %d errors",
                        successCount, skipCount, errorCount)
        );

        String message = String.format("Import completed: %d processed, %d created, %d skipped, %d errors",
                totalRows, successCount, skipCount, errorCount);
        log.info(message);

        return new ImportResult(totalRows, successCount, skipCount, errorCount, message);
    }

    /**
     * Process a single CSV row into an Employee entity.
     */
    private Employee processRow(String[] row) {
        if (row.length < 7) {
            log.warn("Row has insufficient columns: {}", row.length);
            return null;
        }

        String username = getValue(row, 0);
        String password = getValue(row, 1);
        String email = getValue(row, 2);
        String firstName = getValue(row, 3);
        String lastName = getValue(row, 4);
        String salaryStr = getValue(row, 5);
        String hireDateStr = getValue(row, 6);
        String dobStr = row.length > 7 ? getValue(row, 7) : null;

        // Validate required fields
        if (username == null || email == null || salaryStr == null || hireDateStr == null) {
            log.warn("Missing required fields for row");
            return null;
        }

        // Check for duplicates
        if (employeeRepository.existsByUsername(username.toLowerCase())) {
            log.warn("Duplicate username: {}", username);
            return null;
        }
        if (employeeRepository.existsByEmail(email.toLowerCase())) {
            log.warn("Duplicate email: {}", email);
            return null;
        }

        // Parse values
        BigDecimal salary;
        try {
            salary = new BigDecimal(salaryStr.replace(",", "").replace("$", ""));
        } catch (NumberFormatException e) {
            log.warn("Invalid salary: {}", salaryStr);
            return null;
        }

        LocalDate hireDate;
        try {
            hireDate = LocalDate.parse(hireDateStr, DATE_FORMATTER);
        } catch (DateTimeParseException e) {
            log.warn("Invalid hire date: {}", hireDateStr);
            return null;
        }

        LocalDate dob = null;
        if (dobStr != null && !dobStr.isBlank()) {
            try {
                dob = LocalDate.parse(dobStr, DATE_FORMATTER);
            } catch (DateTimeParseException e) {
                log.warn("Invalid date of birth: {}", dobStr);
            }
        }

        return Employee.builder()
                .username(username.toLowerCase().trim())
                .passwordHash(passwordEncoder.encode(password != null ? password : "changeme123"))
                .email(email.toLowerCase().trim())
                .firstName(firstName != null ? firstName.trim() : "")
                .lastName(lastName != null ? lastName.trim() : "")
                .salary(salary)
                .hireDate(hireDate)
                .dateOfBirth(dob)
                .role(Role.EMPLOYEE)
                .active(true)
                .build();
    }

    private String getValue(String[] row, int index) {
        if (index >= row.length) return null;
        String value = row[index];
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
