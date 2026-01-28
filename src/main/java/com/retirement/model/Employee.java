package com.retirement.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Employee entity representing a user in the retirement system.
 * Demonstrates Java Core OOP principles and JPA mappings.
 */
@Entity
@Table(name = "employees")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters")
    private String username;

    @Column(nullable = false)
    @NotBlank(message = "Password is required")
    private String passwordHash;

    @Column(unique = true, nullable = false)
    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    @NotBlank(message = "First name is required")
    private String firstName;

    @NotBlank(message = "Last name is required")
    private String lastName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role = Role.EMPLOYEE;

    @Column(precision = 12, scale = 2)
    @NotNull(message = "Salary is required")
    @DecimalMin(value = "0.00", message = "Salary must be positive")
    private BigDecimal salary;

    @NotNull(message = "Hire date is required")
    private LocalDate hireDate;

    private LocalDate dateOfBirth;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Column(nullable = false)
    private boolean active = true;

    // Bidirectional relationship with contributions
    @OneToMany(mappedBy = "employee", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Contribution> contributions = new ArrayList<>();

    // One-to-one relationship with account
    @OneToOne(mappedBy = "employee", cascade = CascadeType.ALL, orphanRemoval = true)
    private Account account;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /**
     * Calculates the employee's years of service for vesting purposes.
     * Uses Java Core date calculations.
     */
    public int getYearsOfService() {
        if (hireDate == null) {
            return 0;
        }
        return (int) java.time.temporal.ChronoUnit.YEARS.between(hireDate, LocalDate.now());
    }

    /**
     * Checks if employee is eligible for catch-up contributions (age 50+).
     */
    public boolean isEligibleForCatchUp() {
        if (dateOfBirth == null) {
            return false;
        }
        int age = (int) java.time.temporal.ChronoUnit.YEARS.between(dateOfBirth, LocalDate.now());
        return age >= 50;
    }

    /**
     * Returns the employee's full name.
     */
    public String getFullName() {
        return firstName + " " + lastName;
    }

    /**
     * Helper method to add a contribution to the employee.
     */
    public void addContribution(Contribution contribution) {
        contributions.add(contribution);
        contribution.setEmployee(this);
    }

    /**
     * Helper method to remove a contribution from the employee.
     */
    public void removeContribution(Contribution contribution) {
        contributions.remove(contribution);
        contribution.setEmployee(null);
    }
}
