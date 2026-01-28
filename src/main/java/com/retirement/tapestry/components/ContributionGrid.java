package com.retirement.tapestry.components;

import com.retirement.model.Contribution;
import org.apache.tapestry5.annotations.Parameter;
import org.apache.tapestry5.annotations.Property;

import java.math.BigDecimal;
import java.util.List;

/**
 * Tapestry component for displaying a grid of contributions.
 */
public class ContributionGrid {

    @Parameter(required = true)
    @Property
    private List<Contribution> contributions;

    @Property
    private Contribution contribution; // For loop iteration

    public BigDecimal getTotalContributions() {
        return contributions.stream()
                .map(Contribution::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getTotalMatch() {
        return contributions.stream()
                .map(Contribution::getMatchAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getGrandTotal() {
        return contributions.stream()
                .map(Contribution::getTotalContribution)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public boolean hasContributions() {
        return contributions != null && !contributions.isEmpty();
    }

    public int getContributionCount() {
        return contributions != null ? contributions.size() : 0;
    }
}
