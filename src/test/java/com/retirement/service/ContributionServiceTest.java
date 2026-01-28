package com.retirement.service;

import com.retirement.config.RetirementProperties;
import com.retirement.exception.ContributionLimitExceededException;
import com.retirement.exception.InvalidContributionException;
import com.retirement.model.*;
import com.retirement.repository.ContributionRepository;
import com.retirement.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for ContributionService.
 * Tests business logic for contribution processing and match calculations.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ContributionServiceTest {

    @Mock
    private ContributionRepository contributionRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private AccountService accountService;

    @Mock
    private AuditService auditService;

    @Mock
    private RetirementProperties retirementProperties;

    @InjectMocks
    private ContributionService contributionService;

    private Employee testEmployee;
    private RetirementProperties.ContributionConfig contributionConfig;
    private RetirementProperties.MatchConfig matchConfig;

    @BeforeEach
    void setUp() {
        testEmployee = Employee.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .firstName("Test")
                .lastName("User")
                .salary(new BigDecimal("100000"))
                .hireDate(LocalDate.of(2020, 1, 1))
                .role(Role.EMPLOYEE)
                .active(true)
                .build();

        // Set up configuration mocks
        contributionConfig = new RetirementProperties.ContributionConfig();
        contributionConfig.setAnnualLimit(new BigDecimal("22500"));
        contributionConfig.setCatchUpLimit(new BigDecimal("7500"));
        contributionConfig.setCatchUpAge(50);

        matchConfig = new RetirementProperties.MatchConfig();
        matchConfig.setPercentage(50);
        matchConfig.setMaxSalaryPercentage(6);
    }

    @Nested
    @DisplayName("Match Calculation Tests")
    class MatchCalculationTests {

        @Test
        @DisplayName("Should calculate correct match for contribution within limits")
        void calculateMatch_withinLimits_returnsCorrectMatch() {
            // Given: Employee with $100,000 salary, 50% match up to 6%
            when(retirementProperties.getMatch()).thenReturn(matchConfig);

            // When: Contributing $4,000
            BigDecimal contribution = new BigDecimal("4000");
            BigDecimal match = contributionService.calculateMatch(testEmployee, contribution);

            // Then: Match should be 50% of $4,000 = $2,000
            assertThat(match).isEqualByComparingTo(new BigDecimal("2000.00"));
        }

        @Test
        @DisplayName("Should cap match at 6% of salary")
        void calculateMatch_exceedsMaxSalaryPercentage_capsMatch() {
            // Given: Employee with $100,000 salary, 50% match up to 6%
            when(retirementProperties.getMatch()).thenReturn(matchConfig);

            // When: Contributing $10,000 (exceeds 6% of salary = $6,000)
            BigDecimal contribution = new BigDecimal("10000");
            BigDecimal match = contributionService.calculateMatch(testEmployee, contribution);

            // Then: Match should be 50% of $6,000 (max matchable) = $3,000
            assertThat(match).isEqualByComparingTo(new BigDecimal("3000.00"));
        }

        @Test
        @DisplayName("Should handle small contributions correctly")
        void calculateMatch_smallContribution_returnsCorrectMatch() {
            when(retirementProperties.getMatch()).thenReturn(matchConfig);

            BigDecimal contribution = new BigDecimal("100");
            BigDecimal match = contributionService.calculateMatch(testEmployee, contribution);

            // 50% of $100 = $50
            assertThat(match).isEqualByComparingTo(new BigDecimal("50.00"));
        }
    }

    @Nested
    @DisplayName("Contribution Validation Tests")
    class ContributionValidationTests {

        @Test
        @DisplayName("Should reject negative contribution amount")
        void addContribution_negativeAmount_throwsException() {
            assertThatThrownBy(() ->
                    contributionService.addContribution(1L, new BigDecimal("-100"),
                            LocalDate.now(), ContributionType.PRE_TAX))
                    .isInstanceOf(InvalidContributionException.class)
                    .hasMessageContaining("positive");
        }

        @Test
        @DisplayName("Should reject zero contribution amount")
        void addContribution_zeroAmount_throwsException() {
            assertThatThrownBy(() ->
                    contributionService.addContribution(1L, BigDecimal.ZERO,
                            LocalDate.now(), ContributionType.PRE_TAX))
                    .isInstanceOf(InvalidContributionException.class);
        }

        @Test
        @DisplayName("Should reject future contribution date")
        void addContribution_futureDate_throwsException() {
            when(employeeRepository.findById(1L)).thenReturn(Optional.of(testEmployee));

            LocalDate futureDate = LocalDate.now().plusDays(1);

            assertThatThrownBy(() ->
                    contributionService.addContribution(1L, new BigDecimal("1000"),
                            futureDate, ContributionType.PRE_TAX))
                    .isInstanceOf(InvalidContributionException.class)
                    .hasMessageContaining("future");
        }

        @Test
        @DisplayName("Should reject contribution exceeding annual limit")
        void addContribution_exceedsLimit_throwsException() {
            // Given: Employee has $20,000 YTD, limit is $22,500
            when(employeeRepository.findById(1L)).thenReturn(Optional.of(testEmployee));
            when(retirementProperties.getContribution()).thenReturn(contributionConfig);
            when(retirementProperties.getEffectiveAnnualLimit(false))
                    .thenReturn(new BigDecimal("22500"));
            when(contributionRepository.sumContributionsByEmployeeAndYear(eq(1L), anyInt()))
                    .thenReturn(new BigDecimal("20000"));

            // When/Then: Trying to contribute $5,000 should fail
            assertThatThrownBy(() ->
                    contributionService.addContribution(1L, new BigDecimal("5000"),
                            LocalDate.now(), ContributionType.PRE_TAX))
                    .isInstanceOf(ContributionLimitExceededException.class);
        }
    }

    @Nested
    @DisplayName("Successful Contribution Tests")
    class SuccessfulContributionTests {

        @Test
        @DisplayName("Should process valid contribution successfully")
        void addContribution_validContribution_succeeds() {
            // Given
            when(employeeRepository.findById(1L)).thenReturn(Optional.of(testEmployee));
            when(retirementProperties.getContribution()).thenReturn(contributionConfig);
            when(retirementProperties.getMatch()).thenReturn(matchConfig);
            when(retirementProperties.getEffectiveAnnualLimit(false))
                    .thenReturn(new BigDecimal("22500"));
            when(contributionRepository.sumContributionsByEmployeeAndYear(eq(1L), anyInt()))
                    .thenReturn(BigDecimal.ZERO);

            Contribution savedContribution = Contribution.builder()
                    .id(1L)
                    .employee(testEmployee)
                    .amount(new BigDecimal("1000"))
                    .matchAmount(new BigDecimal("500"))
                    .contributionDate(LocalDate.now())
                    .type(ContributionType.PRE_TAX)
                    .processed(true)
                    .build();

            when(contributionRepository.save(any(Contribution.class))).thenReturn(savedContribution);

            // When
            Contribution result = contributionService.addContribution(
                    1L, new BigDecimal("1000"), LocalDate.now(), ContributionType.PRE_TAX);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getAmount()).isEqualByComparingTo(new BigDecimal("1000"));
            assertThat(result.getMatchAmount()).isEqualByComparingTo(new BigDecimal("500"));

            verify(accountService).addContribution(eq(1L), any(BigDecimal.class), any(BigDecimal.class));
            verify(auditService).logAction(eq(AuditAction.CONTRIBUTION_ADDED), anyString(),
                    anyLong(), anyLong(), anyString(), anyString());
        }
    }

    @Nested
    @DisplayName("Contribution Summary Tests")
    class ContributionSummaryTests {

        @Test
        @DisplayName("Should calculate correct remaining allowance")
        void getRemainingAllowance_withExistingContributions_returnsCorrectAmount() {
            when(employeeRepository.findById(1L)).thenReturn(Optional.of(testEmployee));
            when(retirementProperties.getEffectiveAnnualLimit(false))
                    .thenReturn(new BigDecimal("22500"));
            when(contributionRepository.sumContributionsByEmployeeAndYear(eq(1L), anyInt()))
                    .thenReturn(new BigDecimal("15000"));

            BigDecimal remaining = contributionService.getRemainingAllowance(1L);

            // $22,500 - $15,000 = $7,500
            assertThat(remaining).isEqualByComparingTo(new BigDecimal("7500"));
        }

        @Test
        @DisplayName("Should return zero when limit is reached")
        void getRemainingAllowance_limitReached_returnsZero() {
            when(employeeRepository.findById(1L)).thenReturn(Optional.of(testEmployee));
            when(retirementProperties.getEffectiveAnnualLimit(false))
                    .thenReturn(new BigDecimal("22500"));
            when(contributionRepository.sumContributionsByEmployeeAndYear(eq(1L), anyInt()))
                    .thenReturn(new BigDecimal("25000")); // Over limit

            BigDecimal remaining = contributionService.getRemainingAllowance(1L);

            assertThat(remaining).isEqualByComparingTo(BigDecimal.ZERO);
        }
    }
}
