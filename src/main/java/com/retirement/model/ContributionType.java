package com.retirement.model;

/**
 * Types of retirement contributions.
 * PRE_TAX: Traditional 401(k) contributions (tax-deferred)
 * ROTH: After-tax Roth 401(k) contributions
 */
public enum ContributionType {
    PRE_TAX("Pre-Tax (Traditional)"),
    ROTH("Roth (After-Tax)");

    private final String displayName;

    ContributionType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
