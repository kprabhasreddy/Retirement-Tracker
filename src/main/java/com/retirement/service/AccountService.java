package com.retirement.service;

import com.retirement.config.RetirementProperties;
import com.retirement.exception.EmployeeNotFoundException;
import com.retirement.model.Account;
import com.retirement.model.AuditAction;
import com.retirement.model.Employee;
import com.retirement.repository.AccountRepository;
import com.retirement.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Service for retirement account management.
 * Handles balance updates, vesting calculations, and account queries.
 *
 * Demonstrates Java Advanced features:
 * - CompletableFuture for async operations
 * - ReentrantLock for thread safety
 * - Scheduled tasks for periodic updates
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AccountService {

    private final AccountRepository accountRepository;
    private final EmployeeRepository employeeRepository;
    private final AuditService auditService;
    private final RetirementProperties retirementProperties;

    // Lock for thread-safe balance updates
    private final ReentrantLock balanceLock = new ReentrantLock();

    /**
     * Get account by employee ID.
     */
    @Transactional(readOnly = true)
    public Account getAccountByEmployeeId(Long employeeId) {
        return accountRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(employeeId));
    }

    /**
     * Get account by username.
     */
    @Transactional(readOnly = true)
    public Optional<Account> getAccountByUsername(String username) {
        return accountRepository.findByEmployeeUsername(username);
    }

    /**
     * Add a contribution to the account.
     * Thread-safe operation to prevent race conditions.
     */
    @Transactional
    public Account addContribution(Long employeeId, BigDecimal contributionAmount, BigDecimal matchAmount) {
        balanceLock.lock();
        try {
            Account account = getAccountByEmployeeId(employeeId);

            BigDecimal previousBalance = account.getTotalBalance();

            account.addContribution(contributionAmount, matchAmount);
            account = accountRepository.save(account);

            log.info("Account updated for employee {}: Balance ${} -> ${}",
                    employeeId, previousBalance, account.getTotalBalance());

            return account;

        } finally {
            balanceLock.unlock();
        }
    }

    /**
     * Update vesting for an employee based on years of service.
     */
    @Transactional
    public Account updateVesting(Long employeeId) {
        Account account = getAccountByEmployeeId(employeeId);
        Employee employee = account.getEmployee();

        int yearsOfService = employee.getYearsOfService();
        int previousVesting = account.getVestingPercentage();

        Map<Integer, Integer> vestingSchedule = retirementProperties.getVesting().getSchedule();
        account.updateVesting(yearsOfService, vestingSchedule);

        if (account.getVestingPercentage() != previousVesting) {
            account = accountRepository.save(account);

            auditService.logActionWithValues(
                    AuditAction.VESTING_UPDATED,
                    "Account",
                    account.getId(),
                    employeeId,
                    employee.getUsername(),
                    "Vesting updated based on " + yearsOfService + " years of service",
                    previousVesting + "%",
                    account.getVestingPercentage() + "%"
            );

            log.info("Vesting updated for employee {}: {}% -> {}%",
                    employee.getUsername(), previousVesting, account.getVestingPercentage());
        }

        return account;
    }

    /**
     * Async recalculation of all balances.
     * Uses CompletableFuture for non-blocking execution.
     */
    @Async
    public CompletableFuture<Void> recalculateAllBalancesAsync() {
        return CompletableFuture.runAsync(() -> {
            log.info("Starting async balance recalculation for all accounts");
            List<Account> accounts = accountRepository.findAll();

            accounts.forEach(account -> {
                account.recalculateTotalBalance();
                account.recalculateVestedBalance();
                accountRepository.save(account);
            });

            log.info("Completed balance recalculation for {} accounts", accounts.size());
        });
    }

    /**
     * Scheduled task to update vesting for all employees.
     * Runs monthly on the first day at 2 AM.
     */
    @Scheduled(cron = "0 0 2 1 * ?")
    @Transactional
    public void updateAllVesting() {
        log.info("Starting scheduled vesting update for all employees");

        List<Account> accounts = accountRepository.findByVestingPercentageLessThan(100);
        int updatedCount = 0;

        for (Account account : accounts) {
            try {
                Employee employee = account.getEmployee();
                int previousVesting = account.getVestingPercentage();

                Map<Integer, Integer> vestingSchedule = retirementProperties.getVesting().getSchedule();
                account.updateVesting(employee.getYearsOfService(), vestingSchedule);

                if (account.getVestingPercentage() != previousVesting) {
                    accountRepository.save(account);
                    updatedCount++;

                    log.debug("Vesting updated for {}: {}% -> {}%",
                            employee.getUsername(), previousVesting, account.getVestingPercentage());
                }
            } catch (Exception e) {
                log.error("Failed to update vesting for account {}: {}",
                        account.getId(), e.getMessage());
            }
        }

        log.info("Completed vesting update: {} accounts updated", updatedCount);
    }

    /**
     * Scheduled task to reset YTD values at the start of each year.
     * Runs on January 1st at midnight.
     */
    @Scheduled(cron = "0 0 0 1 1 ?")
    @Transactional
    public void resetYearToDateValues() {
        log.info("Starting scheduled YTD reset for all accounts");

        List<Account> accounts = accountRepository.findAll();

        accounts.forEach(account -> {
            account.resetYtdValues();
            accountRepository.save(account);
        });

        log.info("Completed YTD reset for {} accounts", accounts.size());
    }

    /**
     * Get total assets under management.
     */
    @Transactional(readOnly = true)
    public BigDecimal getTotalAUM() {
        return accountRepository.calculateTotalAUM();
    }

    /**
     * Get total vested balance across all accounts.
     */
    @Transactional(readOnly = true)
    public BigDecimal getTotalVestedBalance() {
        return accountRepository.calculateTotalVestedBalance();
    }

    /**
     * Get accounts by vesting percentage range.
     */
    @Transactional(readOnly = true)
    public List<Account> getAccountsByVestingRange(int minPercentage, int maxPercentage) {
        return accountRepository.findByVestingPercentageBetween(minPercentage, maxPercentage);
    }

    /**
     * Get high-balance accounts (for reporting).
     */
    @Transactional(readOnly = true)
    public List<Account> getHighBalanceAccounts(BigDecimal threshold) {
        return accountRepository.findByTotalBalanceGreaterThan(threshold);
    }

    /**
     * Account summary for dashboard display.
     */
    public record AccountSummary(
            BigDecimal totalBalance,
            BigDecimal vestedBalance,
            BigDecimal unvestedBalance,
            int vestingPercentage,
            BigDecimal ytdContributions,
            BigDecimal ytdEmployerMatch,
            BigDecimal employeeContributions,
            BigDecimal employerMatch
    ) {}

    /**
     * Get account summary for an employee.
     */
    @Transactional(readOnly = true)
    public AccountSummary getAccountSummary(Long employeeId) {
        Account account = getAccountByEmployeeId(employeeId);

        return new AccountSummary(
                account.getTotalBalance(),
                account.getVestedBalance(),
                account.getUnvestedAmount(),
                account.getVestingPercentage(),
                account.getYtdContributions(),
                account.getYtdEmployerMatch(),
                account.getEmployeeContributions(),
                account.getEmployerMatch()
        );
    }
}
