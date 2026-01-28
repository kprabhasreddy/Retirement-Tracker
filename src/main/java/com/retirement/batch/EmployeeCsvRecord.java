package com.retirement.batch;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DTO representing a single row in the employee CSV import file.
 */
@Data
public class EmployeeCsvRecord {
    private String username;
    private String password;
    private String email;
    private String firstName;
    private String lastName;
    private BigDecimal salary;
    private LocalDate hireDate;
    private LocalDate dateOfBirth;
}
