package com.retirement.exception;

import java.math.BigDecimal;

/**
 * Exception thrown when a contribution would exceed IRS limits.
 */
public class ContributionLimitExceededException extends InvalidContributionException {

    private final BigDecimal attemptedAmount;
    private final BigDecimal currentYtd;
    private final BigDecimal annualLimit;

    public ContributionLimitExceededException(BigDecimal attemptedAmount,
                                               BigDecimal currentYtd,
                                               BigDecimal annualLimit) {
        super(String.format(
            "Contribution of $%.2f would exceed annual limit. Current YTD: $%.2f, Annual limit: $%.2f",
            attemptedAmount, currentYtd, annualLimit), "LIMIT_EXCEEDED");
        this.attemptedAmount = attemptedAmount;
        this.currentYtd = currentYtd;
        this.annualLimit = annualLimit;
    }

    public BigDecimal getAttemptedAmount() {
        return attemptedAmount;
    }

    public BigDecimal getCurrentYtd() {
        return currentYtd;
    }

    public BigDecimal getAnnualLimit() {
        return annualLimit;
    }

    public BigDecimal getRemainingAllowance() {
        return annualLimit.subtract(currentYtd);
    }
}
