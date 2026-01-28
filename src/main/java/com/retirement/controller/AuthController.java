package com.retirement.controller;

import com.retirement.controller.dto.EmployeeDTO;
import com.retirement.controller.dto.RegisterRequest;
import com.retirement.model.Employee;
import com.retirement.security.CustomUserDetails;
import com.retirement.service.EmployeeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST controller for authentication operations.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final EmployeeService employeeService;

    /**
     * Register a new employee.
     */
    @PostMapping("/register")
    public ResponseEntity<EmployeeDTO> register(@Valid @RequestBody RegisterRequest request) {
        log.info("Registration request for username: {}", request.username());

        Employee employee = employeeService.registerEmployee(
                request.username(),
                request.password(),
                request.email(),
                request.firstName(),
                request.lastName(),
                request.salary(),
                request.hireDate()
        );

        if (request.dateOfBirth() != null) {
            employeeService.updateProfile(
                    employee.getId(),
                    null,
                    null,
                    null,
                    request.dateOfBirth()
            );
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(EmployeeDTO.from(employee));
    }

    /**
     * Get current user information.
     */
    @GetMapping("/me")
    public ResponseEntity<EmployeeDTO> getCurrentUser(@AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(EmployeeDTO.from(userDetails.getEmployee()));
    }

    /**
     * Check if username is available.
     */
    @GetMapping("/check-username")
    public ResponseEntity<Map<String, Boolean>> checkUsername(@RequestParam String username) {
        boolean available = !employeeService.usernameExists(username);
        return ResponseEntity.ok(Map.of("available", available));
    }

    /**
     * Check if email is available.
     */
    @GetMapping("/check-email")
    public ResponseEntity<Map<String, Boolean>> checkEmail(@RequestParam String email) {
        boolean available = !employeeService.emailExists(email);
        return ResponseEntity.ok(Map.of("available", available));
    }
}
