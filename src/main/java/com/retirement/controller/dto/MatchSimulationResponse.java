package com.retirement.controller.dto;

import java.math.BigDecimal;

/**
 * Response DTO for match simulation.
 */
public record MatchSimulationResponse(
        BigDecimal proposedAmount,
        BigDecimal estimatedMatch,
        BigDecimal totalContribution,
        BigDecimal currentYtd,
        BigDecimal remainingAllowance,
        BigDecimal annualLimit,
        boolean wouldExceedLimit
) {}
