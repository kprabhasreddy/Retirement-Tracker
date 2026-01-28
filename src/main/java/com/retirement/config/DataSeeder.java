package com.retirement.config;

import com.retirement.model.*;
import com.retirement.repository.AccountRepository;
import com.retirement.repository.ContributionRepository;
import com.retirement.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Seeds the database with sample data for development and demo purposes.
 * Only runs in development/demo profiles.
 */
@Component
@Profile({"dev", "demo", "!test"})
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final EmployeeRepository employeeRepository;
    private final AccountRepository accountRepository;
    private final ContributionRepository contributionRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (employeeRepository.count() > 0) {
            log.info("Database already seeded, skipping...");
            return;
        }

        log.info("Seeding database with sample data...");

        // Create Admin User
        Employee admin = createEmployee(
                "admin", "admin123", "admin@retirement.com",
                "System", "Administrator",
                new BigDecimal("120000"),
                LocalDate.of(2018, 1, 1),
                LocalDate.of(1980, 5, 15),
                Role.ADMIN
        );
        createAccount(admin, 100, new BigDecimal("50000"), new BigDecimal("25000"));
        log.info("Created admin user: admin / admin123");

        // Create Employee 1: John Smith (5+ years, fully vested)
        Employee john = createEmployee(
                "jsmith", "password123", "john.smith@example.com",
                "John", "Smith",
                new BigDecimal("85000"),
                LocalDate.of(2019, 3, 15),
                LocalDate.of(1985, 8, 22),
                Role.EMPLOYEE
        );
        Account johnAccount = createAccount(john, 100, new BigDecimal("45000"), new BigDecimal("22500"));
        createContributions(john, johnAccount);
        log.info("Created employee: jsmith / password123");

        // Create Employee 2: Jane Doe (3 years, 60% vested)
        Employee jane = createEmployee(
                "jdoe", "password123", "jane.doe@example.com",
                "Jane", "Doe",
                new BigDecimal("95000"),
                LocalDate.of(2021, 6, 1),
                LocalDate.of(1990, 12, 10),
                Role.EMPLOYEE
        );
        Account janeAccount = createAccount(jane, 60, new BigDecimal("28000"), new BigDecimal("14000"));
        createContributions(jane, janeAccount);
        log.info("Created employee: jdoe / password123");

        // Create Employee 3: Bob Wilson (1 year, 20% vested)
        Employee bob = createEmployee(
                "bwilson", "password123", "bob.wilson@example.com",
                "Bob", "Wilson",
                new BigDecimal("72000"),
                LocalDate.of(2023, 2, 1),
                LocalDate.of(1992, 4, 5),
                Role.EMPLOYEE
        );
        Account bobAccount = createAccount(bob, 20, new BigDecimal("8000"), new BigDecimal("4000"));
        createContributions(bob, bobAccount);
        log.info("Created employee: bwilson / password123");

        // Create Employee 4: Sarah Johnson (new hire, 0% vested)
        Employee sarah = createEmployee(
                "sjohnson", "password123", "sarah.johnson@example.com",
                "Sarah", "Johnson",
                new BigDecimal("110000"),
                LocalDate.of(2024, 9, 1),
                LocalDate.of(1988, 7, 18),
                Role.EMPLOYEE
        );
        createAccount(sarah, 0, new BigDecimal("2000"), new BigDecimal("1000"));
        log.info("Created employee: sjohnson / password123");

        // Create Employee 5: Catch-up eligible (50+)
        Employee mike = createEmployee(
                "mgreen", "password123", "mike.green@example.com",
                "Mike", "Green",
                new BigDecimal("130000"),
                LocalDate.of(2017, 4, 1),
                LocalDate.of(1972, 3, 30), // Over 50, catch-up eligible
                Role.EMPLOYEE
        );
        createAccount(mike, 100, new BigDecimal("125000"), new BigDecimal("62500"));
        log.info("Created employee: mgreen / password123 (catch-up eligible)");

        log.info("Database seeding completed!");
        log.info("=".repeat(50));
        log.info("Sample Login Credentials:");
        log.info("  Admin:    admin / admin123");
        log.info("  Employee: jsmith / password123");
        log.info("  Employee: jdoe / password123");
        log.info("=".repeat(50));
    }

    private Employee createEmployee(String username, String password, String email,
                                    String firstName, String lastName,
                                    BigDecimal salary, LocalDate hireDate,
                                    LocalDate dateOfBirth, Role role) {
        Employee employee = Employee.builder()
                .username(username)
                .passwordHash(passwordEncoder.encode(password))
                .email(email)
                .firstName(firstName)
                .lastName(lastName)
                .salary(salary)
                .hireDate(hireDate)
                .dateOfBirth(dateOfBirth)
                .role(role)
                .active(true)
                .build();

        return employeeRepository.save(employee);
    }

    private Account createAccount(Employee employee, int vestingPercentage,
                                  BigDecimal employeeContributions, BigDecimal employerMatch) {
        BigDecimal vestedMatch = employerMatch
                .multiply(BigDecimal.valueOf(vestingPercentage))
                .divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP);

        Account account = Account.builder()
                .employee(employee)
                .employeeContributions(employeeContributions)
                .employerMatch(employerMatch)
                .totalBalance(employeeContributions.add(employerMatch))
                .vestedBalance(employeeContributions.add(vestedMatch))
                .vestingPercentage(vestingPercentage)
                .ytdContributions(new BigDecimal("5000"))
                .ytdEmployerMatch(new BigDecimal("2500"))
                .build();

        return accountRepository.save(account);
    }

    private void createContributions(Employee employee, Account account) {
        // Create some historical contributions
        LocalDate today = LocalDate.now();

        List<Contribution> contributions = List.of(
                Contribution.builder()
                        .employee(employee)
                        .amount(new BigDecimal("1000"))
                        .matchAmount(new BigDecimal("500"))
                        .contributionDate(today.minusMonths(1))
                        .type(ContributionType.PRE_TAX)
                        .processed(true)
                        .build(),
                Contribution.builder()
                        .employee(employee)
                        .amount(new BigDecimal("1500"))
                        .matchAmount(new BigDecimal("750"))
                        .contributionDate(today.minusMonths(2))
                        .type(ContributionType.PRE_TAX)
                        .processed(true)
                        .build(),
                Contribution.builder()
                        .employee(employee)
                        .amount(new BigDecimal("500"))
                        .matchAmount(new BigDecimal("250"))
                        .contributionDate(today.minusMonths(3))
                        .type(ContributionType.ROTH)
                        .processed(true)
                        .build()
        );

        contributionRepository.saveAll(contributions);
    }
}
