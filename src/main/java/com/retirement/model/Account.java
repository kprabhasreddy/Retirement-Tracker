package com.retirement.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * Account entity representing an employee's retirement account.
 * Tracks total balance, vested balance, and vesting status.
 * Uses BigDecimal for financial precision (Java Advanced).
 */
@Entity
@Table(name = "accounts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "employee_id", nullable = false, unique = true)
    private Employee employee;

    /**
     * Total account balance (employee contributions + employer match).
     */
    @Column(precision = 14, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal totalBalance = BigDecimal.ZERO;

    /**
     * Employee's own contributions only.
     */
    @Column(precision = 14, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal employeeContributions = BigDecimal.ZERO;

    /**
     * Employer matching contributions.
     */
    @Column(precision = 14, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal employerMatch = BigDecimal.ZERO;

    /**
     * Vested balance (what the employee can take if they leave).
     * Employee contributions are always 100% vested.
     * Employer match vests according to schedule.
     */
    @Column(precision = 14, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal vestedBalance = BigDecimal.ZERO;

    /**
     * Current vesting percentage for employer match (0-100).
     */
    @Column(nullable = false)
    @Builder.Default
    private int vestingPercentage = 0;

    /**
     * Year-to-date employee contributions (resets each year).
     */
    @Column(precision = 14, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal ytdContributions = BigDecimal.ZERO;

    /**
     * Year-to-date employer match (resets each year).
     */
    @Column(precision = 14, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal ytdEmployerMatch = BigDecimal.ZERO;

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
     * Adds a contribution to the account with employer match.
     * Thread-safe operation should be managed at service level.
     *
     * @param contributionAmount employee contribution amount
     * @param matchAmount employer match amount
     */
    public void addContribution(BigDecimal contributionAmount, BigDecimal matchAmount) {
        this.employeeContributions = this.employeeContributions.add(contributionAmount);
        this.employerMatch = this.employerMatch.add(matchAmount);
        this.ytdContributions = this.ytdContributions.add(contributionAmount);
        this.ytdEmployerMatch = this.ytdEmployerMatch.add(matchAmount);
        recalculateTotalBalance();
        recalculateVestedBalance();
    }

    /**
     * Recalculates total balance from components.
     */
    public void recalculateTotalBalance() {
        this.totalBalance = this.employeeContributions.add(this.employerMatch);
    }

    /**
     * Recalculates vested balance based on current vesting percentage.
     * Employee contributions are always 100% vested.
     */
    public void recalculateVestedBalance() {
        BigDecimal vestedMatch = this.employerMatch
                .multiply(BigDecimal.valueOf(vestingPercentage))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        this.vestedBalance = this.employeeContributions.add(vestedMatch);
    }

    /**
     * Updates vesting percentage based on years of service.
     *
     * @param yearsOfService employee's years of service
     * @param vestingSchedule map of years to vesting percentage
     */
    public void updateVesting(int yearsOfService, java.util.Map<Integer, Integer> vestingSchedule) {
        int newVestingPercentage = vestingSchedule.entrySet().stream()
                .filter(entry -> yearsOfService >= entry.getKey())
                .mapToInt(java.util.Map.Entry::getValue)
                .max()
                .orElse(0);

        this.vestingPercentage = newVestingPercentage;
        recalculateVestedBalance();
    }

    /**
     * Resets year-to-date values (called at start of new year).
     */
    public void resetYtdValues() {
        this.ytdContributions = BigDecimal.ZERO;
        this.ytdEmployerMatch = BigDecimal.ZERO;
    }

    /**
     * Returns the unvested portion of the employer match.
     */
    public BigDecimal getUnvestedAmount() {
        return this.totalBalance.subtract(this.vestedBalance);
    }
}
