package com.retirement.controller.dto;

import com.retirement.model.Contribution;
import com.retirement.model.ContributionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Response DTO for contribution data.
 */
public record ContributionResponse(
        Long id,
        BigDecimal amount,
        BigDecimal matchAmount,
        BigDecimal totalContribution,
        LocalDate contributionDate,
        ContributionType type,
        String typeDisplayName,
        String description,
        boolean processed,
        LocalDateTime createdAt
) {
    public static ContributionResponse from(Contribution contribution) {
        return new ContributionResponse(
                contribution.getId(),
                contribution.getAmount(),
                contribution.getMatchAmount(),
                contribution.getTotalContribution(),
                contribution.getContributionDate(),
                contribution.getType(),
                contribution.getType().getDisplayName(),
                contribution.getDescription(),
                contribution.isProcessed(),
                contribution.getCreatedAt()
        );
    }
}
