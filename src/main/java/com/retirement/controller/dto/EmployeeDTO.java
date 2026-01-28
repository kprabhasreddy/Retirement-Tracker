package com.retirement.controller.dto;

import com.retirement.model.Employee;
import com.retirement.model.Role;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DTO for employee data (excludes sensitive info like password).
 */
public record EmployeeDTO(
        Long id,
        String username,
        String email,
        String firstName,
        String lastName,
        String fullName,
        Role role,
        BigDecimal salary,
        LocalDate hireDate,
        LocalDate dateOfBirth,
        int yearsOfService,
        boolean active,
        LocalDateTime createdAt
) {
    public static EmployeeDTO from(Employee employee) {
        return new EmployeeDTO(
                employee.getId(),
                employee.getUsername(),
                employee.getEmail(),
                employee.getFirstName(),
                employee.getLastName(),
                employee.getFullName(),
                employee.getRole(),
                employee.getSalary(),
                employee.getHireDate(),
                employee.getDateOfBirth(),
                employee.getYearsOfService(),
                employee.isActive(),
                employee.getCreatedAt()
        );
    }
}
