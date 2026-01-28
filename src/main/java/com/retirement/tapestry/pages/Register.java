package com.retirement.tapestry.pages;

import com.retirement.model.Employee;
import com.retirement.service.EmployeeService;
import org.apache.tapestry5.alerts.AlertManager;
import org.apache.tapestry5.annotations.InjectComponent;
import org.apache.tapestry5.annotations.Property;
import org.apache.tapestry5.corelib.components.Form;
import org.apache.tapestry5.corelib.components.TextField;
import org.apache.tapestry5.ioc.annotations.Inject;
import org.slf4j.Logger;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Registration page for new employees.
 */
public class Register {

    @Inject
    private Logger logger;

    @Inject
    private EmployeeService employeeService;

    @Inject
    private AlertManager alertManager;

    @InjectComponent
    private Form registerForm;

    @InjectComponent("username")
    private TextField usernameField;

    @Property
    private String username;

    @Property
    private String password;

    @Property
    private String confirmPassword;

    @Property
    private String email;

    @Property
    private String firstName;

    @Property
    private String lastName;

    @Property
    private BigDecimal salary;

    @Property
    private LocalDate hireDate;

    @Property
    private LocalDate dateOfBirth;

    void setupRender() {
        // Set default hire date to today
        if (hireDate == null) {
            hireDate = LocalDate.now();
        }
    }

    void onValidateFromRegisterForm() {
        // Validate password match
        if (password != null && !password.equals(confirmPassword)) {
            registerForm.recordError("Passwords do not match.");
        }

        // Validate username availability
        if (username != null && employeeService.usernameExists(username)) {
            registerForm.recordError(usernameField, "Username is already taken.");
        }

        // Validate email availability
        if (email != null && employeeService.emailExists(email)) {
            registerForm.recordError("Email is already registered.");
        }

        // Validate password strength
        if (password != null && password.length() < 8) {
            registerForm.recordError("Password must be at least 8 characters.");
        }
    }

    Object onSuccessFromRegisterForm() {
        try {
            Employee employee = employeeService.registerEmployee(
                    username, password, email, firstName, lastName, salary, hireDate
            );

            if (dateOfBirth != null) {
                employeeService.updateProfile(employee.getId(), null, null, null, dateOfBirth);
            }

            logger.info("New employee registered: {}", username);
            alertManager.success("Registration successful! Please log in.");

            return Login.class;

        } catch (Exception e) {
            logger.error("Registration failed", e);
            registerForm.recordError("Registration failed: " + e.getMessage());
            return null;
        }
    }
}
