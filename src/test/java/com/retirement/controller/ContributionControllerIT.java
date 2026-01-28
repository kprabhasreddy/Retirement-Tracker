package com.retirement.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retirement.RetirementApplication;
import com.retirement.controller.dto.ContributionRequest;
import com.retirement.model.ContributionType;
import com.retirement.model.Employee;
import com.retirement.model.Role;
import com.retirement.repository.EmployeeRepository;
import com.retirement.service.EmployeeService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for ContributionController.
 * Tests full request/response cycle with security.
 */
@SpringBootTest(classes = RetirementApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ContributionControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private EmployeeRepository employeeRepository;

    private Employee testEmployee;

    @BeforeEach
    void setUp() {
        // Create a test employee
        testEmployee = employeeService.registerEmployee(
                "testcontrib",
                "password123",
                "testcontrib@example.com",
                "Test",
                "Contributor",
                new BigDecimal("100000"),
                LocalDate.of(2020, 1, 1)
        );
    }

    @Nested
    @DisplayName("Add Contribution Tests")
    class AddContributionTests {

        @Test
        @DisplayName("Should add contribution when authenticated")
        void addContribution_authenticated_succeeds() throws Exception {
            ContributionRequest request = new ContributionRequest(
                    new BigDecimal("1000"),
                    LocalDate.now(),
                    ContributionType.PRE_TAX,
                    "Test contribution"
            );

            mockMvc.perform(post("/api/contributions")
                            .with(user(testEmployee.getUsername()).roles("EMPLOYEE"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.amount", is(1000)))
                    .andExpect(jsonPath("$.matchAmount", greaterThan(0)))
                    .andExpect(jsonPath("$.type", is("PRE_TAX")));
        }

        @Test
        @DisplayName("Should return 401 when not authenticated")
        void addContribution_notAuthenticated_returns401() throws Exception {
            ContributionRequest request = new ContributionRequest(
                    new BigDecimal("1000"),
                    LocalDate.now(),
                    ContributionType.PRE_TAX,
                    null
            );

            mockMvc.perform(post("/api/contributions")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("Should return 400 for invalid contribution amount")
        void addContribution_invalidAmount_returns400() throws Exception {
            ContributionRequest request = new ContributionRequest(
                    new BigDecimal("-100"),
                    LocalDate.now(),
                    ContributionType.PRE_TAX,
                    null
            );

            mockMvc.perform(post("/api/contributions")
                            .with(user(testEmployee.getUsername()).roles("EMPLOYEE"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("Get Contributions Tests")
    class GetContributionsTests {

        @Test
        @DisplayName("Should return contributions for authenticated user")
        void getContributions_authenticated_returnsContributions() throws Exception {
            mockMvc.perform(get("/api/contributions")
                            .with(user(testEmployee.getUsername()).roles("EMPLOYEE")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", isA(java.util.List.class)));
        }

        @Test
        @DisplayName("Should return YTD total")
        void getYtdTotal_authenticated_returnsTotal() throws Exception {
            mockMvc.perform(get("/api/contributions/ytd")
                            .with(user(testEmployee.getUsername()).roles("EMPLOYEE")))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("0")));
        }
    }

    @Nested
    @DisplayName("Match Simulation Tests")
    class MatchSimulationTests {

        @Test
        @DisplayName("Should simulate match correctly")
        void simulateMatch_validAmount_returnsSimulation() throws Exception {
            String requestBody = "{\"proposedAmount\": 1000}";

            mockMvc.perform(post("/api/contributions/simulate-match")
                            .with(user(testEmployee.getUsername()).roles("EMPLOYEE"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestBody))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.proposedAmount", is(1000)))
                    .andExpect(jsonPath("$.estimatedMatch", greaterThan(0)))
                    .andExpect(jsonPath("$.wouldExceedLimit", is(false)));
        }
    }
}
