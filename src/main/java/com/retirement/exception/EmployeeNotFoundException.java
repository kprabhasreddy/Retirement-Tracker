package com.retirement.exception;

/**
 * Exception thrown when an employee cannot be found.
 */
public class EmployeeNotFoundException extends RuntimeException {

    private final Long employeeId;

    public EmployeeNotFoundException(Long employeeId) {
        super("Employee not found with ID: " + employeeId);
        this.employeeId = employeeId;
    }

    public EmployeeNotFoundException(String username) {
        super("Employee not found with username: " + username);
        this.employeeId = null;
    }

    public Long getEmployeeId() {
        return employeeId;
    }
}
