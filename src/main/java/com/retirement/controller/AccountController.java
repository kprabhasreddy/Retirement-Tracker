package com.retirement.controller;

import com.retirement.controller.dto.AccountSummaryDTO;
import com.retirement.model.Account;
import com.retirement.security.CustomUserDetails;
import com.retirement.service.AccountService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

/**
 * REST controller for account operations.
 */
@RestController
@RequestMapping("/api/account")
@RequiredArgsConstructor
@Slf4j
public class AccountController {

    private final AccountService accountService;

    /**
     * Get account summary for the current user.
     */
    @GetMapping
    public ResponseEntity<AccountSummaryDTO> getMyAccount(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        Account account = accountService.getAccountByEmployeeId(userDetails.getId());
        return ResponseEntity.ok(AccountSummaryDTO.from(account));
    }

    /**
     * Get just the balance for the current user.
     */
    @GetMapping("/balance")
    public ResponseEntity<BigDecimal> getBalance(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        Account account = accountService.getAccountByEmployeeId(userDetails.getId());
        return ResponseEntity.ok(account.getTotalBalance());
    }

    /**
     * Get vested balance for the current user.
     */
    @GetMapping("/vested")
    public ResponseEntity<BigDecimal> getVestedBalance(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        Account account = accountService.getAccountByEmployeeId(userDetails.getId());
        return ResponseEntity.ok(account.getVestedBalance());
    }

    /**
     * Get vesting percentage for the current user.
     */
    @GetMapping("/vesting-percentage")
    public ResponseEntity<Integer> getVestingPercentage(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        Account account = accountService.getAccountByEmployeeId(userDetails.getId());
        return ResponseEntity.ok(account.getVestingPercentage());
    }

    /**
     * Get detailed account summary using the service summary method.
     */
    @GetMapping("/summary")
    public ResponseEntity<AccountService.AccountSummary> getAccountSummary(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        AccountService.AccountSummary summary = accountService.getAccountSummary(userDetails.getId());
        return ResponseEntity.ok(summary);
    }

    /**
     * Get account for a specific employee (admin only).
     */
    @GetMapping("/employee/{employeeId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AccountSummaryDTO> getAccountByEmployee(@PathVariable Long employeeId) {
        Account account = accountService.getAccountByEmployeeId(employeeId);
        return ResponseEntity.ok(AccountSummaryDTO.from(account));
    }

    /**
     * Trigger vesting update for the current user.
     */
    @PostMapping("/update-vesting")
    public ResponseEntity<AccountSummaryDTO> updateVesting(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        Account account = accountService.updateVesting(userDetails.getId());
        return ResponseEntity.ok(AccountSummaryDTO.from(account));
    }
}
