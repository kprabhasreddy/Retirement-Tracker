package com.retirement.tapestry.components;

import com.retirement.model.Account;
import org.apache.tapestry5.annotations.Parameter;
import org.apache.tapestry5.annotations.Property;

import java.math.BigDecimal;

/**
 * Tapestry component for displaying account summary information.
 */
public class AccountSummary {

    @Parameter(required = true)
    @Property
    private Account account;

    public BigDecimal getUnvestedAmount() {
        return account.getTotalBalance().subtract(account.getVestedBalance());
    }

    public boolean isFullyVested() {
        return account.getVestingPercentage() >= 100;
    }

    public String getVestingStatusClass() {
        int pct = account.getVestingPercentage();
        if (pct >= 100) return "vesting-full";
        if (pct >= 60) return "vesting-high";
        if (pct >= 40) return "vesting-medium";
        return "vesting-low";
    }
}
