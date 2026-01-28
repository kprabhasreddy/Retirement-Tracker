package com.retirement.service;

import com.retirement.config.RetirementProperties;
import com.retirement.model.Account;
import com.retirement.model.Employee;
import com.retirement.model.Role;
import com.retirement.repository.AccountRepository;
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
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for AccountService.
 * Tests balance updates, vesting calculations, and account operations.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private AuditService auditService;

    @Mock
    private RetirementProperties retirementProperties;

    @InjectMocks
    private AccountService accountService;

    private Employee testEmployee;
    private Account testAccount;
    private RetirementProperties.VestingConfig vestingConfig;

    @BeforeEach
    void setUp() {
        testEmployee = Employee.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .firstName("Test")
                .lastName("User")
                .salary(new BigDecimal("100000"))
                .hireDate(LocalDate.now().minusYears(3)) // 3 years of service
                .role(Role.EMPLOYEE)
                .active(true)
                .build();

        testAccount = Account.builder()
                .id(1L)
                .employee(testEmployee)
                .totalBalance(BigDecimal.ZERO)
                .employeeContributions(BigDecimal.ZERO)
                .employerMatch(BigDecimal.ZERO)
                .vestedBalance(BigDecimal.ZERO)
                .vestingPercentage(0)
                .ytdContributions(BigDecimal.ZERO)
                .ytdEmployerMatch(BigDecimal.ZERO)
                .build();

        // Set up vesting config
        vestingConfig = new RetirementProperties.VestingConfig();
        Map<Integer, Integer> schedule = new HashMap<>();
        schedule.put(1, 20);
        schedule.put(2, 40);
        schedule.put(3, 60);
        schedule.put(4, 80);
        schedule.put(5, 100);
        vestingConfig.setSchedule(schedule);
    }

    @Nested
    @DisplayName("Add Contribution Tests")
    class AddContributionTests {

        @Test
        @DisplayName("Should update balance when contribution is added")
        void addContribution_validAmounts_updatesBalance() {
            // Given
            when(accountRepository.findByEmployeeId(1L)).thenReturn(Optional.of(testAccount));
            when(accountRepository.save(any(Account.class))).thenAnswer(i -> i.getArgument(0));

            BigDecimal contributionAmount = new BigDecimal("1000");
            BigDecimal matchAmount = new BigDecimal("500");

            // When
            Account result = accountService.addContribution(1L, contributionAmount, matchAmount);

            // Then
            assertThat(result.getEmployeeContributions()).isEqualByComparingTo(new BigDecimal("1000"));
            assertThat(result.getEmployerMatch()).isEqualByComparingTo(new BigDecimal("500"));
            assertThat(result.getTotalBalance()).isEqualByComparingTo(new BigDecimal("1500"));
            assertThat(result.getYtdContributions()).isEqualByComparingTo(new BigDecimal("1000"));
            assertThat(result.getYtdEmployerMatch()).isEqualByComparingTo(new BigDecimal("500"));

            verify(accountRepository).save(testAccount);
        }

        @Test
        @DisplayName("Should accumulate multiple contributions")
        void addContribution_multipleContributions_accumulates() {
            // Given
            testAccount.setEmployeeContributions(new BigDecimal("5000"));
            testAccount.setEmployerMatch(new BigDecimal("2500"));
            testAccount.setTotalBalance(new BigDecimal("7500"));
            testAccount.setYtdContributions(new BigDecimal("5000"));
            testAccount.setYtdEmployerMatch(new BigDecimal("2500"));

            when(accountRepository.findByEmployeeId(1L)).thenReturn(Optional.of(testAccount));
            when(accountRepository.save(any(Account.class))).thenAnswer(i -> i.getArgument(0));

            // When
            Account result = accountService.addContribution(1L,
                    new BigDecimal("1000"), new BigDecimal("500"));

            // Then
            assertThat(result.getEmployeeContributions()).isEqualByComparingTo(new BigDecimal("6000"));
            assertThat(result.getEmployerMatch()).isEqualByComparingTo(new BigDecimal("3000"));
            assertThat(result.getTotalBalance()).isEqualByComparingTo(new BigDecimal("9000"));
        }
    }

    @Nested
    @DisplayName("Vesting Calculation Tests")
    class VestingCalculationTests {

        @Test
        @DisplayName("Should calculate correct vesting for 3 years of service")
        void updateVesting_threeYearsService_returns60Percent() {
            // Given: Employee with 3 years of service
            testAccount.setEmployeeContributions(new BigDecimal("10000"));
            testAccount.setEmployerMatch(new BigDecimal("5000"));
            testAccount.setTotalBalance(new BigDecimal("15000"));

            when(accountRepository.findByEmployeeId(1L)).thenReturn(Optional.of(testAccount));
            when(retirementProperties.getVesting()).thenReturn(vestingConfig);
            when(accountRepository.save(any(Account.class))).thenAnswer(i -> i.getArgument(0));

            // When
            Account result = accountService.updateVesting(1L);

            // Then: 60% vested
            assertThat(result.getVestingPercentage()).isEqualTo(60);
            // Vested = $10,000 (employee, 100%) + $3,000 (60% of $5,000 match) = $13,000
            assertThat(result.getVestedBalance()).isEqualByComparingTo(new BigDecimal("13000.00"));
        }

        @Test
        @DisplayName("Should be fully vested after 5 years")
        void updateVesting_fiveYearsService_returns100Percent() {
            // Given: Employee with 5 years of service
            testEmployee.setHireDate(LocalDate.now().minusYears(5));
            testAccount.setEmployeeContributions(new BigDecimal("20000"));
            testAccount.setEmployerMatch(new BigDecimal("10000"));
            testAccount.setTotalBalance(new BigDecimal("30000"));

            when(accountRepository.findByEmployeeId(1L)).thenReturn(Optional.of(testAccount));
            when(retirementProperties.getVesting()).thenReturn(vestingConfig);
            when(accountRepository.save(any(Account.class))).thenAnswer(i -> i.getArgument(0));

            // When
            Account result = accountService.updateVesting(1L);

            // Then: 100% vested
            assertThat(result.getVestingPercentage()).isEqualTo(100);
            assertThat(result.getVestedBalance()).isEqualByComparingTo(new BigDecimal("30000.00"));
        }

        @Test
        @DisplayName("Should have zero vesting for new employee")
        void updateVesting_newEmployee_returnsZeroPercent() {
            // Given: New employee (0 years)
            testEmployee.setHireDate(LocalDate.now().plusMonths(1)); // Future hire date for testing
            testAccount.setEmployerMatch(new BigDecimal("1000"));
            testAccount.setEmployeeContributions(new BigDecimal("2000"));
            testAccount.setTotalBalance(new BigDecimal("3000"));

            when(accountRepository.findByEmployeeId(1L)).thenReturn(Optional.of(testAccount));
            when(retirementProperties.getVesting()).thenReturn(vestingConfig);
            when(accountRepository.save(any(Account.class))).thenAnswer(i -> i.getArgument(0));

            // When
            Account result = accountService.updateVesting(1L);

            // Then: 0% vested on employer match
            assertThat(result.getVestingPercentage()).isEqualTo(0);
            // Only employee contributions are vested
            assertThat(result.getVestedBalance()).isEqualByComparingTo(new BigDecimal("2000.00"));
        }
    }

    @Nested
    @DisplayName("Account Summary Tests")
    class AccountSummaryTests {

        @Test
        @DisplayName("Should return correct account summary")
        void getAccountSummary_validAccount_returnsCorrectSummary() {
            // Given
            testAccount.setTotalBalance(new BigDecimal("50000"));
            testAccount.setVestedBalance(new BigDecimal("40000"));
            testAccount.setEmployeeContributions(new BigDecimal("30000"));
            testAccount.setEmployerMatch(new BigDecimal("20000"));
            testAccount.setVestingPercentage(80);
            testAccount.setYtdContributions(new BigDecimal("5000"));
            testAccount.setYtdEmployerMatch(new BigDecimal("2500"));

            when(accountRepository.findByEmployeeId(1L)).thenReturn(Optional.of(testAccount));

            // When
            AccountService.AccountSummary summary = accountService.getAccountSummary(1L);

            // Then
            assertThat(summary.totalBalance()).isEqualByComparingTo(new BigDecimal("50000"));
            assertThat(summary.vestedBalance()).isEqualByComparingTo(new BigDecimal("40000"));
            assertThat(summary.unvestedBalance()).isEqualByComparingTo(new BigDecimal("10000"));
            assertThat(summary.vestingPercentage()).isEqualTo(80);
            assertThat(summary.ytdContributions()).isEqualByComparingTo(new BigDecimal("5000"));
            assertThat(summary.employeeContributions()).isEqualByComparingTo(new BigDecimal("30000"));
        }
    }
}
