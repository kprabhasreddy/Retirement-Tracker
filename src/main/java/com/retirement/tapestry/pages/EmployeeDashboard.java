package com.retirement.tapestry.pages;

import com.retirement.model.Account;
import com.retirement.model.Contribution;
import com.retirement.model.ContributionType;
import com.retirement.model.Employee;
import com.retirement.security.CustomUserDetails;
import com.retirement.service.AccountService;
import com.retirement.service.ContributionService;
import org.apache.tapestry5.annotations.Property;
import org.apache.tapestry5.annotations.SessionState;
import org.apache.tapestry5.ioc.annotations.Inject;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Main employee dashboard page.
 * Shows account summary, recent contributions, and contribution form.
 */
public class EmployeeDashboard {

    @Inject
    private AccountService accountService;

    @Inject
    private ContributionService contributionService;

    // Account data
    @Property
    private Account account;

    @Property
    private Employee employee;

    @Property
    private BigDecimal remainingAllowance;

    @Property
    private ContributionService.ContributionSummary contributionSummary;

    // Contribution list
    @Property
    private List<Contribution> recentContributions;

    @Property
    private Contribution contribution; // For loop iteration

    // Contribution form
    @Property
    private BigDecimal contributionAmount;

    @Property
    private LocalDate contributionDate;

    @Property
    private ContributionType contributionType;

    void setupRender() {
        CustomUserDetails userDetails = getCurrentUser();
        if (userDetails == null) {
            return;
        }

        employee = userDetails.getEmployee();
        account = accountService.getAccountByEmployeeId(employee.getId());
        remainingAllowance = contributionService.getRemainingAllowance(employee.getId());
        contributionSummary = contributionService.getContributionSummary(
                employee.getId(), LocalDate.now().getYear()
        );
        recentContributions = contributionService.getContributionsByEmployee(employee.getId());

        // Default form values
        if (contributionDate == null) {
            contributionDate = LocalDate.now();
        }
        if (contributionType == null) {
            contributionType = ContributionType.PRE_TAX;
        }
    }

    Object onActivate() {
        if (getCurrentUser() == null) {
            return Login.class;
        }
        return null;
    }

    /**
     * Handle contribution form submission.
     */
    void onSuccessFromContributionForm() {
        CustomUserDetails userDetails = getCurrentUser();
        if (userDetails == null) {
            return;
        }

        contributionService.addContribution(
                userDetails.getId(),
                contributionAmount,
                contributionDate,
                contributionType
        );

        // Refresh data
        setupRender();

        // Clear form
        contributionAmount = null;
        contributionDate = LocalDate.now();
    }

    /**
     * Get contribution types for select.
     */
    public ContributionType[] getContributionTypes() {
        return ContributionType.values();
    }

    /**
     * Get current year for display.
     */
    public int getCurrentYear() {
        return LocalDate.now().getYear();
    }

    private CustomUserDetails getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails) {
            return (CustomUserDetails) auth.getPrincipal();
        }
        return null;
    }
}
