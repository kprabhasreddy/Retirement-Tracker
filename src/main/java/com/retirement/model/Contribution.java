package com.retirement.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Contribution entity representing a single retirement contribution.
 * Demonstrates inheritance capability (PRE_TAX vs ROTH types).
 * Uses BigDecimal for financial precision.
 */
@Entity
@Table(name = "contributions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Contribution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    /**
     * Contribution amount from employee.
     */
    @Column(precision = 12, scale = 2, nullable = false)
    @NotNull(message = "Contribution amount is required")
    @DecimalMin(value = "0.01", message = "Contribution must be at least $0.01")
    private BigDecimal amount;

    /**
     * Employer match amount (calculated by system).
     */
    @Column(precision = 12, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal matchAmount = BigDecimal.ZERO;

    /**
     * Date of the contribution.
     */
    @NotNull(message = "Contribution date is required")
    private LocalDate contributionDate;

    /**
     * Type of contribution (PRE_TAX or ROTH).
     */
    @Enumerated(EnumType.STRING)
    @NotNull(message = "Contribution type is required")
    private ContributionType type;

    /**
     * Optional description or note.
     */
    @Size(max = 500)
    private String description;

    /**
     * Whether this contribution has been processed.
     */
    @Column(nullable = false)
    @Builder.Default
    private boolean processed = false;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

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
     * Returns total contribution including employer match.
     */
    public BigDecimal getTotalContribution() {
        return amount.add(matchAmount);
    }

    /**
     * Returns the year of this contribution (for annual limit calculations).
     */
    public int getContributionYear() {
        return contributionDate.getYear();
    }

    /**
     * Validates that the contribution date is not in the future.
     * Uses Java Core date validation.
     */
    public boolean isValidDate() {
        return !contributionDate.isAfter(LocalDate.now());
    }

    /**
     * Marks this contribution as processed after account update.
     */
    public void markProcessed() {
        this.processed = true;
    }

    /**
     * Factory method to create a pre-tax contribution.
     */
    public static Contribution createPreTax(Employee employee, BigDecimal amount, LocalDate date) {
        return Contribution.builder()
                .employee(employee)
                .amount(amount)
                .contributionDate(date)
                .type(ContributionType.PRE_TAX)
                .build();
    }

    /**
     * Factory method to create a Roth contribution.
     */
    public static Contribution createRoth(Employee employee, BigDecimal amount, LocalDate date) {
        return Contribution.builder()
                .employee(employee)
                .amount(amount)
                .contributionDate(date)
                .type(ContributionType.ROTH)
                .build();
    }
}
