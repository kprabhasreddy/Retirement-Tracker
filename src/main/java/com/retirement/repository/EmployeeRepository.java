package com.retirement.repository;

import com.retirement.model.Employee;
import com.retirement.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for Employee entity operations.
 * Uses Spring Data JPA for automatic implementation.
 */
@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    /**
     * Find employee by username (for authentication).
     */
    Optional<Employee> findByUsername(String username);

    /**
     * Find employee by email.
     */
    Optional<Employee> findByEmail(String email);

    /**
     * Check if username exists.
     */
    boolean existsByUsername(String username);

    /**
     * Check if email exists.
     */
    boolean existsByEmail(String email);

    /**
     * Find all employees by role.
     */
    List<Employee> findByRole(Role role);

    /**
     * Find all active employees.
     */
    List<Employee> findByActiveTrue();

    /**
     * Find all active employees by role.
     */
    List<Employee> findByRoleAndActiveTrue(Role role);

    /**
     * Search employees by name (first or last).
     */
    @Query("SELECT e FROM Employee e WHERE " +
           "LOWER(e.firstName) LIKE LOWER(CONCAT('%', :name, '%')) OR " +
           "LOWER(e.lastName) LIKE LOWER(CONCAT('%', :name, '%'))")
    List<Employee> searchByName(@Param("name") String name);

    /**
     * Find employees hired in a specific year.
     */
    @Query("SELECT e FROM Employee e WHERE YEAR(e.hireDate) = :year")
    List<Employee> findByHireYear(@Param("year") int year);

    /**
     * Count active employees by role.
     */
    long countByRoleAndActiveTrue(Role role);
}
