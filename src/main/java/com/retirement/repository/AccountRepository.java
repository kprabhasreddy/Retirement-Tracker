package com.retirement.repository;

import com.retirement.model.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Repository for Account entity operations.
 */
@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {

    /**
     * Find account by employee ID.
     */
    Optional<Account> findByEmployeeId(Long employeeId);

    /**
     * Find account by employee username.
     */
    @Query("SELECT a FROM Account a WHERE a.employee.username = :username")
    Optional<Account> findByEmployeeUsername(@Param("username") String username);

    /**
     * Find all accounts with balance above threshold.
     */
    List<Account> findByTotalBalanceGreaterThan(BigDecimal threshold);

    /**
     * Find accounts needing vesting update (not 100% vested).
     */
    List<Account> findByVestingPercentageLessThan(int maxPercentage);

    /**
     * Calculate total assets under management.
     */
    @Query("SELECT COALESCE(SUM(a.totalBalance), 0) FROM Account a")
    BigDecimal calculateTotalAUM();

    /**
     * Calculate total vested balance across all accounts.
     */
    @Query("SELECT COALESCE(SUM(a.vestedBalance), 0) FROM Account a")
    BigDecimal calculateTotalVestedBalance();

    /**
     * Find accounts by vesting percentage range.
     */
    List<Account> findByVestingPercentageBetween(int min, int max);
}
