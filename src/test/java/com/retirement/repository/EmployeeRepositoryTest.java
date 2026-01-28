package com.retirement.repository;

import com.retirement.model.Employee;
import com.retirement.model.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Repository tests for EmployeeRepository.
 * Uses @DataJpaTest for slice testing with an in-memory database.
 */
@DataJpaTest
class EmployeeRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private EmployeeRepository employeeRepository;

    private Employee testEmployee;

    @BeforeEach
    void setUp() {
        testEmployee = Employee.builder()
                .username("johndoe")
                .passwordHash("hashedpassword")
                .email("john.doe@example.com")
                .firstName("John")
                .lastName("Doe")
                .role(Role.EMPLOYEE)
                .salary(new BigDecimal("75000"))
                .hireDate(LocalDate.of(2020, 1, 15))
                .active(true)
                .build();

        entityManager.persist(testEmployee);
        entityManager.flush();
    }

    @Test
    @DisplayName("Should find employee by username")
    void findByUsername_existingUser_returnsEmployee() {
        Optional<Employee> found = employeeRepository.findByUsername("johndoe");

        assertThat(found).isPresent();
        assertThat(found.get().getEmail()).isEqualTo("john.doe@example.com");
    }

    @Test
    @DisplayName("Should return empty for non-existing username")
    void findByUsername_nonExistingUser_returnsEmpty() {
        Optional<Employee> found = employeeRepository.findByUsername("nonexistent");

        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should find employee by email")
    void findByEmail_existingEmail_returnsEmployee() {
        Optional<Employee> found = employeeRepository.findByEmail("john.doe@example.com");

        assertThat(found).isPresent();
        assertThat(found.get().getUsername()).isEqualTo("johndoe");
    }

    @Test
    @DisplayName("Should check if username exists")
    void existsByUsername_existingUser_returnsTrue() {
        boolean exists = employeeRepository.existsByUsername("johndoe");

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Should check if email exists")
    void existsByEmail_existingEmail_returnsTrue() {
        boolean exists = employeeRepository.existsByEmail("john.doe@example.com");

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Should find employees by role")
    void findByRole_employeeRole_returnsEmployees() {
        // Add another employee
        Employee admin = Employee.builder()
                .username("admin")
                .passwordHash("hashedpassword")
                .email("admin@example.com")
                .firstName("Admin")
                .lastName("User")
                .role(Role.ADMIN)
                .salary(new BigDecimal("100000"))
                .hireDate(LocalDate.of(2019, 1, 1))
                .active(true)
                .build();
        entityManager.persist(admin);
        entityManager.flush();

        List<Employee> employees = employeeRepository.findByRole(Role.EMPLOYEE);

        assertThat(employees).hasSize(1);
        assertThat(employees.get(0).getUsername()).isEqualTo("johndoe");
    }

    @Test
    @DisplayName("Should find active employees only")
    void findByActiveTrue_mixedStatus_returnsOnlyActive() {
        // Add inactive employee
        Employee inactive = Employee.builder()
                .username("inactive")
                .passwordHash("hashedpassword")
                .email("inactive@example.com")
                .firstName("Inactive")
                .lastName("User")
                .role(Role.EMPLOYEE)
                .salary(new BigDecimal("50000"))
                .hireDate(LocalDate.of(2018, 1, 1))
                .active(false)
                .build();
        entityManager.persist(inactive);
        entityManager.flush();

        List<Employee> activeEmployees = employeeRepository.findByActiveTrue();

        assertThat(activeEmployees).hasSize(1);
        assertThat(activeEmployees).allMatch(Employee::isActive);
    }

    @Test
    @DisplayName("Should search employees by name")
    void searchByName_partialMatch_returnsMatches() {
        // Add more employees
        Employee jane = Employee.builder()
                .username("janedoe")
                .passwordHash("hashedpassword")
                .email("jane.doe@example.com")
                .firstName("Jane")
                .lastName("Doe")
                .role(Role.EMPLOYEE)
                .salary(new BigDecimal("80000"))
                .hireDate(LocalDate.of(2021, 3, 1))
                .active(true)
                .build();
        entityManager.persist(jane);
        entityManager.flush();

        List<Employee> results = employeeRepository.searchByName("Doe");

        assertThat(results).hasSize(2);
    }

    @Test
    @DisplayName("Should count active employees by role")
    void countByRoleAndActiveTrue_employeeRole_returnsCount() {
        long count = employeeRepository.countByRoleAndActiveTrue(Role.EMPLOYEE);

        assertThat(count).isEqualTo(1);
    }
}
