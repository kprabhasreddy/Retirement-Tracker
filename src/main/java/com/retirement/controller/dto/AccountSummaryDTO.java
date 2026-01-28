package com.retirement.controller.dto;

import com.retirement.model.Account;

import java.math.BigDecimal;

/**
 * DTO for account summary data.
 */
public record AccountSummaryDTO(
        Long id,
        Long employeeId,
        String employeeName,
        BigDecimal totalBalance,
        BigDecimal vestedBalance,
        BigDecimal unvestedBalance,
        BigDecimal employeeContributions,
        BigDecimal employerMatch,
        int vestingPercentage,
        BigDecimal ytdContributions,
        BigDecimal ytdEmployerMatch
) {
    public static AccountSummaryDTO from(Account account) {
        return new AccountSummaryDTO(
                account.getId(),
                account.getEmployee().getId(),
                account.getEmployee().getFullName(),
                account.getTotalBalance(),
                account.getVestedBalance(),
                account.getUnvestedAmount(),
                account.getEmployeeContributions(),
                account.getEmployerMatch(),
                account.getVestingPercentage(),
                account.getYtdContributions(),
                account.getYtdEmployerMatch()
        );
    }
}
