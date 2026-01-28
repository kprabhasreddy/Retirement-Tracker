package com.retirement.service;

import com.retirement.config.RetirementProperties;
import com.retirement.exception.ContributionLimitExceededException;
import com.retirement.exception.EmployeeNotFoundException;
import com.retirement.exception.InvalidContributionException;
import com.retirement.model.*;
import com.retirement.repository.ContributionRepository;
import com.retirement.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

/**
 * Service for contribution management.
 * Implements business rules for 401(k) contributions including:
 * - IRS limit validation
 * - Employer match calculations
 * - Thread-safe contribution processing
 *
 * Demonstrates Java Advanced features:
 * - Streams and lambdas for filtering/calculations
 * - BigDecimal for financial precision
 * - ReentrantLock for thread safety
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ContributionService {

    private final ContributionRepository contributionRepository;
    private final EmployeeRepository employeeRepository;
    private final AccountService accountService;
    private final AuditService auditService;
    private final RetirementProperties retirementProperties;

    // Lock for thread-safe contribution processing
    private final ReentrantLock contributionLock = new ReentrantLock();

    /**
     * Add a new contribution for an employee.
     * Validates against IRS limits, calculates employer match, and updates account.
     *
     * @param employeeId the employee ID
     * @param amount contribution amount
     * @param contributionDate date of contribution
     * @param type PRE_TAX or ROTH
     * @return the created contribution with calculated match
     */
    @Transactional
    public Contribution addContribution(Long employeeId, BigDecimal amount,
                                        LocalDate contributionDate, ContributionType type) {
        log.info("Adding contribution for employee {}: ${} on {}", employeeId, amount, contributionDate);

        // Validate input
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidContributionException("Contribution amount must be positive");
        }
        if (contributionDate == null) {
            throw new InvalidContributionException("Contribution date is required");
        }
        if (contributionDate.isAfter(LocalDate.now())) {
            throw new InvalidContributionException("Contribution date cannot be in the future");
        }

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(employeeId));

        // Thread-safe contribution processing
        contributionLock.lock();
        try {
            // Validate against IRS limits
            validateContributionLimits(employee, amount, contributionDate.getYear());

            // Calculate employer match
            BigDecimal matchAmount = calculateMatch(employee, amount);

            // Create contribution
            Contribution contribution = Contribution.builder()
                    .employee(employee)
                    .amount(amount)
                    .matchAmount(matchAmount)
                    .contributionDate(contributionDate)
                    .type(type)
                    .processed(false)
                    .build();

            contribution = contributionRepository.save(contribution);

            // Update account balance
            accountService.addContribution(employeeId, amount, matchAmount);

            // Mark as processed
            contribution.setProcessed(true);
            contribution = contributionRepository.save(contribution);

            // Audit log
            auditService.logAction(
                    AuditAction.CONTRIBUTION_ADDED,
                    "Contribution",
                    contribution.getId(),
                    employeeId,
                    employee.getUsername(),
                    String.format("Contribution: $%.2f (%s), Match: $%.2f",
                            amount, type, matchAmount)
            );

            log.info("Contribution added successfully: ID {}, Amount ${}, Match ${}",
                    contribution.getId(), amount, matchAmount);

            return contribution;

        } finally {
            contributionLock.unlock();
        }
    }

    /**
     * Validate contribution against IRS annual limits.
     * Uses Java streams to calculate YTD contributions.
     */
    private void validateContributionLimits(Employee employee, BigDecimal newAmount, int year) {
        BigDecimal currentYtd = getYearToDateTotal(employee.getId(), year);
        BigDecimal annualLimit = retirementProperties.getEffectiveAnnualLimit(
                employee.isEligibleForCatchUp()
        );

        BigDecimal projectedTotal = currentYtd.add(newAmount);

        if (projectedTotal.compareTo(annualLimit) > 0) {
            throw new ContributionLimitExceededException(newAmount, currentYtd, annualLimit);
        }

        log.debug("Contribution validated: YTD ${} + ${} = ${} (limit: ${})",
                currentYtd, newAmount, projectedTotal, annualLimit);
    }

    /**
     * Calculate employer match for a contribution.
     * Match formula: 50% of contribution up to 6% of salary.
     *
     * Example: If salary is $100,000 and 6% limit, max matchable is $6,000.
     * If employee contributes $4,000, match is 50% = $2,000.
     * If employee contributes $10,000, match is capped at 50% of $6,000 = $3,000.
     */
    public BigDecimal calculateMatch(Employee employee, BigDecimal contributionAmount) {
        // Get match configuration
        int matchPercentage = retirementProperties.getMatch().getPercentage();
        int maxSalaryPercentage = retirementProperties.getMatch().getMaxSalaryPercentage();

        // Calculate maximum matchable contribution (6% of salary)
        BigDecimal maxMatchableAmount = employee.getSalary()
                .multiply(BigDecimal.valueOf(maxSalaryPercentage))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        // Contribution amount eligible for match (capped at max matchable)
        BigDecimal eligibleAmount = contributionAmount.min(maxMatchableAmount);

        // Calculate match (50% of eligible amount)
        BigDecimal matchAmount = eligibleAmount
                .multiply(BigDecimal.valueOf(matchPercentage))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        log.debug("Match calculated: ${} contribution -> ${} match ({}% of up to {}% salary)",
                contributionAmount, matchAmount, matchPercentage, maxSalaryPercentage);

        return matchAmount;
    }

    /**
     * Get year-to-date contribution total for an employee.
     * Uses Java streams for aggregation.
     */
    @Transactional(readOnly = true)
    public BigDecimal getYearToDateTotal(Long employeeId, int year) {
        return contributionRepository.sumContributionsByEmployeeAndYear(employeeId, year);
    }

    /**
     * Get all contributions for an employee.
     */
    @Transactional(readOnly = true)
    public List<Contribution> getContributionsByEmployee(Long employeeId) {
        return contributionRepository.findByEmployeeIdOrderByContributionDateDesc(employeeId);
    }

    /**
     * Get contributions for an employee in a date range.
     */
    @Transactional(readOnly = true)
    public List<Contribution> getContributionsByDateRange(Long employeeId,
                                                          LocalDate startDate,
                                                          LocalDate endDate) {
        return contributionRepository.findByEmployeeIdAndContributionDateBetween(
                employeeId, startDate, endDate);
    }

    /**
     * Get contributions by type for an employee.
     * Demonstrates using streams for filtering.
     */
    @Transactional(readOnly = true)
    public List<Contribution> getContributionsByType(Long employeeId, ContributionType type) {
        return contributionRepository.findByEmployeeIdAndType(employeeId, type);
    }

    /**
     * Calculate remaining contribution allowance for the year.
     */
    @Transactional(readOnly = true)
    public BigDecimal getRemainingAllowance(Long employeeId) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(employeeId));

        BigDecimal annualLimit = retirementProperties.getEffectiveAnnualLimit(
                employee.isEligibleForCatchUp()
        );
        BigDecimal ytd = getYearToDateTotal(employeeId, LocalDate.now().getYear());

        return annualLimit.subtract(ytd).max(BigDecimal.ZERO);
    }

    /**
     * Get contribution summary statistics for an employee.
     * Demonstrates Java streams and functional programming.
     */
    @Transactional(readOnly = true)
    public ContributionSummary getContributionSummary(Long employeeId, int year) {
        List<Contribution> contributions = contributionRepository
                .findByEmployeeIdAndContributionDateBetween(
                        employeeId,
                        LocalDate.of(year, 1, 1),
                        LocalDate.of(year, 12, 31)
                );

        // Calculate totals using streams
        BigDecimal totalContributions = contributions.stream()
                .map(Contribution::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalMatch = contributions.stream()
                .map(Contribution::getMatchAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal preTaxContributions = contributions.stream()
                .filter(c -> c.getType() == ContributionType.PRE_TAX)
                .map(Contribution::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal rothContributions = contributions.stream()
                .filter(c -> c.getType() == ContributionType.ROTH)
                .map(Contribution::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long totalCount = contributions.size();

        return new ContributionSummary(
                year,
                totalContributions,
                totalMatch,
                preTaxContributions,
                rothContributions,
                totalCount
        );
    }

    /**
     * Contribution summary record.
     */
    public record ContributionSummary(
            int year,
            BigDecimal totalContributions,
            BigDecimal totalMatch,
            BigDecimal preTaxContributions,
            BigDecimal rothContributions,
            long contributionCount
    ) {
        public BigDecimal getGrandTotal() {
            return totalContributions.add(totalMatch);
        }
    }

    /**
     * Simulate match amount for a proposed contribution (for UI preview).
     */
    @Transactional(readOnly = true)
    public BigDecimal simulateMatch(Long employeeId, BigDecimal proposedAmount) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(employeeId));
        return calculateMatch(employee, proposedAmount);
    }

    /**
     * Check if a contribution would exceed limits (for UI validation).
     */
    @Transactional(readOnly = true)
    public boolean wouldExceedLimit(Long employeeId, BigDecimal amount) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(employeeId));

        BigDecimal currentYtd = getYearToDateTotal(employeeId, LocalDate.now().getYear());
        BigDecimal annualLimit = retirementProperties.getEffectiveAnnualLimit(
                employee.isEligibleForCatchUp()
        );

        return currentYtd.add(amount).compareTo(annualLimit) > 0;
    }
}
