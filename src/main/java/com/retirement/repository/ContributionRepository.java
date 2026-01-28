package com.retirement.repository;

import com.retirement.model.Contribution;
import com.retirement.model.ContributionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Repository for Contribution entity operations.
 * Contains custom queries for financial calculations using Java streams.
 */
@Repository
public interface ContributionRepository extends JpaRepository<Contribution, Long> {

    /**
     * Find all contributions for an employee.
     */
    List<Contribution> findByEmployeeIdOrderByContributionDateDesc(Long employeeId);

    /**
     * Find contributions by employee and date range.
     */
    List<Contribution> findByEmployeeIdAndContributionDateBetween(
            Long employeeId, LocalDate startDate, LocalDate endDate);

    /**
     * Find contributions by type for an employee.
     */
    List<Contribution> findByEmployeeIdAndType(Long employeeId, ContributionType type);

    /**
     * Sum employee contributions for a specific year.
     */
    @Query("SELECT COALESCE(SUM(c.amount), 0) FROM Contribution c " +
           "WHERE c.employee.id = :employeeId AND YEAR(c.contributionDate) = :year")
    BigDecimal sumContributionsByEmployeeAndYear(
            @Param("employeeId") Long employeeId, @Param("year") int year);

    /**
     * Sum all contributions (employee + match) for a specific year.
     */
    @Query("SELECT COALESCE(SUM(c.amount + c.matchAmount), 0) FROM Contribution c " +
           "WHERE c.employee.id = :employeeId AND YEAR(c.contributionDate) = :year")
    BigDecimal sumTotalContributionsByEmployeeAndYear(
            @Param("employeeId") Long employeeId, @Param("year") int year);

    /**
     * Find unprocessed contributions.
     */
    List<Contribution> findByProcessedFalse();

    /**
     * Count contributions by type for an employee.
     */
    long countByEmployeeIdAndType(Long employeeId, ContributionType type);

    /**
     * Find recent contributions across all employees (for admin dashboard).
     */
    @Query("SELECT c FROM Contribution c ORDER BY c.createdAt DESC")
    List<Contribution> findRecentContributions(org.springframework.data.domain.Pageable pageable);

    /**
     * Find contributions by date range (for reports).
     */
    List<Contribution> findByContributionDateBetweenOrderByContributionDateAsc(
            LocalDate startDate, LocalDate endDate);

    /**
     * Sum all contributions in a period (for reports).
     */
    @Query("SELECT COALESCE(SUM(c.amount), 0) FROM Contribution c " +
           "WHERE c.contributionDate BETWEEN :startDate AND :endDate")
    BigDecimal sumContributionsInPeriod(
            @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    /**
     * Sum employer match in a period (for reports).
     */
    @Query("SELECT COALESCE(SUM(c.matchAmount), 0) FROM Contribution c " +
           "WHERE c.contributionDate BETWEEN :startDate AND :endDate")
    BigDecimal sumMatchInPeriod(
            @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    /**
     * Get monthly contribution totals for an employee (for charts).
     */
    @Query("SELECT MONTH(c.contributionDate) as month, SUM(c.amount) as total " +
           "FROM Contribution c WHERE c.employee.id = :employeeId " +
           "AND YEAR(c.contributionDate) = :year " +
           "GROUP BY MONTH(c.contributionDate) ORDER BY month")
    List<Object[]> getMonthlyContributionTotals(
            @Param("employeeId") Long employeeId, @Param("year") int year);
}
