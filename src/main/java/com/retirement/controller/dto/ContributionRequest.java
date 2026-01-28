package com.retirement.controller.dto;

import com.retirement.model.ContributionType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request DTO for creating a new contribution.
 */
public record ContributionRequest(
        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be at least $0.01")
        @DecimalMax(value = "30000.00", message = "Amount cannot exceed $30,000")
        BigDecimal amount,

        @NotNull(message = "Contribution date is required")
        @PastOrPresent(message = "Contribution date cannot be in the future")
        LocalDate contributionDate,

        @NotNull(message = "Contribution type is required")
        ContributionType type,

        String description
) {}
