package com.retirement.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * Configuration properties for retirement contribution settings.
 * Binds to the 'retirement' prefix in application.yml.
 */
@Configuration
@ConfigurationProperties(prefix = "retirement")
@Data
public class RetirementProperties {

    private ContributionConfig contribution = new ContributionConfig();
    private MatchConfig match = new MatchConfig();
    private VestingConfig vesting = new VestingConfig();

    /**
     * IRS contribution limit settings.
     */
    @Data
    public static class ContributionConfig {
        /**
         * Annual contribution limit (e.g., $22,500 for 2023).
         */
        private BigDecimal annualLimit = new BigDecimal("22500");

        /**
         * Additional catch-up contribution limit for eligible employees.
         */
        private BigDecimal catchUpLimit = new BigDecimal("7500");

        /**
         * Minimum age for catch-up contribution eligibility.
         */
        private int catchUpAge = 50;
    }

    /**
     * Employer match configuration.
     */
    @Data
    public static class MatchConfig {
        /**
         * Employer match percentage (e.g., 50 = 50% match).
         */
        private int percentage = 50;

        /**
         * Maximum salary percentage eligible for match (e.g., 6%).
         */
        private int maxSalaryPercentage = 6;
    }

    /**
     * Vesting schedule configuration.
     */
    @Data
    public static class VestingConfig {
        /**
         * Vesting schedule: years of service -> vesting percentage.
         * Default: 20% per year, 100% at 5 years.
         */
        private Map<Integer, Integer> schedule = new HashMap<>() {{
            put(1, 20);
            put(2, 40);
            put(3, 60);
            put(4, 80);
            put(5, 100);
        }};
    }

    /**
     * Get the effective annual limit for an employee.
     * Includes catch-up contribution if eligible.
     */
    public BigDecimal getEffectiveAnnualLimit(boolean catchUpEligible) {
        if (catchUpEligible) {
            return contribution.getAnnualLimit().add(contribution.getCatchUpLimit());
        }
        return contribution.getAnnualLimit();
    }
}
