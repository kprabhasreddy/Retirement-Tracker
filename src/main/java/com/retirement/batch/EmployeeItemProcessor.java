package com.retirement.batch;

import com.retirement.model.Employee;
import com.retirement.model.Role;
import com.retirement.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Spring Batch processor for validating and transforming employee CSV records.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class EmployeeItemProcessor implements ItemProcessor<EmployeeCsvRecord, Employee> {

    private final PasswordEncoder passwordEncoder;
    private final EmployeeRepository employeeRepository;

    @Override
    public Employee process(EmployeeCsvRecord record) throws Exception {
        log.debug("Processing employee record: {}", record.getUsername());

        // Skip if username or email already exists
        if (employeeRepository.existsByUsername(record.getUsername())) {
            log.warn("Skipping duplicate username: {}", record.getUsername());
            return null;
        }
        if (employeeRepository.existsByEmail(record.getEmail())) {
            log.warn("Skipping duplicate email: {}", record.getEmail());
            return null;
        }

        // Validate required fields
        if (record.getUsername() == null || record.getUsername().isBlank()) {
            log.warn("Skipping record with blank username");
            return null;
        }
        if (record.getEmail() == null || record.getEmail().isBlank()) {
            log.warn("Skipping record with blank email");
            return null;
        }
        if (record.getSalary() == null || record.getSalary().signum() < 0) {
            log.warn("Skipping record with invalid salary: {}", record.getUsername());
            return null;
        }

        // Build Employee entity
        Employee employee = Employee.builder()
                .username(record.getUsername().trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(record.getPassword() != null ?
                        record.getPassword() : "changeme123"))
                .email(record.getEmail().trim().toLowerCase())
                .firstName(record.getFirstName() != null ? record.getFirstName().trim() : "")
                .lastName(record.getLastName() != null ? record.getLastName().trim() : "")
                .salary(record.getSalary())
                .hireDate(record.getHireDate())
                .dateOfBirth(record.getDateOfBirth())
                .role(Role.EMPLOYEE)
                .active(true)
                .build();

        log.info("Processed employee: {} <{}>", employee.getUsername(), employee.getEmail());
        return employee;
    }
}
