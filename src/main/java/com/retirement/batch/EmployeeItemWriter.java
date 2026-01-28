package com.retirement.batch;

import com.retirement.model.Account;
import com.retirement.model.AuditAction;
import com.retirement.model.Employee;
import com.retirement.repository.AccountRepository;
import com.retirement.repository.EmployeeRepository;
import com.retirement.service.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Spring Batch writer for persisting imported employees and creating their accounts.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class EmployeeItemWriter implements ItemWriter<Employee> {

    private final EmployeeRepository employeeRepository;
    private final AccountRepository accountRepository;
    private final AuditService auditService;

    @Override
    @Transactional
    public void write(Chunk<? extends Employee> chunk) throws Exception {
        log.info("Writing {} employee records", chunk.size());

        for (Employee employee : chunk) {
            // Save employee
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

            // Audit log
            auditService.logAction(
                    AuditAction.CSV_IMPORT,
                    "Employee",
                    employee.getId(),
                    null,
                    "SYSTEM",
                    "Employee imported via CSV: " + employee.getUsername()
            );

            log.debug("Saved employee: {} (ID: {})", employee.getUsername(), employee.getId());
        }

        log.info("Successfully wrote {} employees", chunk.size());
    }
}
