package com.retirement.controller;

import com.retirement.config.RetirementProperties;
import com.retirement.controller.dto.*;
import com.retirement.model.Contribution;
import com.retirement.security.CustomUserDetails;
import com.retirement.security.SecurityUtils;
import com.retirement.service.ContributionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * REST controller for contribution operations.
 */
@RestController
@RequestMapping("/api/contributions")
@RequiredArgsConstructor
@Slf4j
public class ContributionController {

    private final ContributionService contributionService;
    private final RetirementProperties retirementProperties;

    /**
     * Add a new contribution for the current user.
     */
    @PostMapping
    public ResponseEntity<ContributionResponse> addContribution(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody ContributionRequest request) {

        log.info("Adding contribution for user {}: ${}", userDetails.getUsername(), request.amount());

        Contribution contribution = contributionService.addContribution(
                userDetails.getId(),
                request.amount(),
                request.contributionDate(),
                request.type()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ContributionResponse.from(contribution));
    }

    /**
     * Get all contributions for the current user.
     */
    @GetMapping
    public ResponseEntity<List<ContributionResponse>> getMyContributions(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        List<ContributionResponse> contributions = contributionService
                .getContributionsByEmployee(userDetails.getId())
                .stream()
                .map(ContributionResponse::from)
                .toList();

        return ResponseEntity.ok(contributions);
    }

    /**
     * Get contributions for a date range.
     */
    @GetMapping("/range")
    public ResponseEntity<List<ContributionResponse>> getContributionsByDateRange(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        List<ContributionResponse> contributions = contributionService
                .getContributionsByDateRange(userDetails.getId(), startDate, endDate)
                .stream()
                .map(ContributionResponse::from)
                .toList();

        return ResponseEntity.ok(contributions);
    }

    /**
     * Get year-to-date total.
     */
    @GetMapping("/ytd")
    public ResponseEntity<BigDecimal> getYearToDateTotal(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(required = false) Integer year) {

        int targetYear = year != null ? year : LocalDate.now().getYear();
        BigDecimal ytd = contributionService.getYearToDateTotal(userDetails.getId(), targetYear);

        return ResponseEntity.ok(ytd);
    }

    /**
     * Get remaining contribution allowance.
     */
    @GetMapping("/remaining")
    public ResponseEntity<BigDecimal> getRemainingAllowance(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        BigDecimal remaining = contributionService.getRemainingAllowance(userDetails.getId());
        return ResponseEntity.ok(remaining);
    }

    /**
     * Get contribution summary for a year.
     */
    @GetMapping("/summary")
    public ResponseEntity<ContributionService.ContributionSummary> getContributionSummary(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(required = false) Integer year) {

        int targetYear = year != null ? year : LocalDate.now().getYear();
        ContributionService.ContributionSummary summary =
                contributionService.getContributionSummary(userDetails.getId(), targetYear);

        return ResponseEntity.ok(summary);
    }

    /**
     * Simulate employer match for a proposed contribution.
     */
    @PostMapping("/simulate-match")
    public ResponseEntity<MatchSimulationResponse> simulateMatch(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody MatchSimulationRequest request) {

        Long employeeId = userDetails.getId();
        BigDecimal proposedAmount = request.proposedAmount();

        BigDecimal estimatedMatch = contributionService.simulateMatch(employeeId, proposedAmount);
        BigDecimal currentYtd = contributionService.getYearToDateTotal(employeeId, LocalDate.now().getYear());
        BigDecimal remainingAllowance = contributionService.getRemainingAllowance(employeeId);
        BigDecimal annualLimit = retirementProperties.getEffectiveAnnualLimit(
                userDetails.getEmployee().isEligibleForCatchUp()
        );
        boolean wouldExceedLimit = contributionService.wouldExceedLimit(employeeId, proposedAmount);

        return ResponseEntity.ok(new MatchSimulationResponse(
                proposedAmount,
                estimatedMatch,
                proposedAmount.add(estimatedMatch),
                currentYtd,
                remainingAllowance,
                annualLimit,
                wouldExceedLimit
        ));
    }

    /**
     * Get contributions for a specific employee (admin only).
     */
    @GetMapping("/employee/{employeeId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ContributionResponse>> getContributionsByEmployee(
            @PathVariable Long employeeId) {

        List<ContributionResponse> contributions = contributionService
                .getContributionsByEmployee(employeeId)
                .stream()
                .map(ContributionResponse::from)
                .toList();

        return ResponseEntity.ok(contributions);
    }
}
