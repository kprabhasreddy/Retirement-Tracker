package com.retirement.tapestry.pages;

import org.apache.tapestry5.annotations.Property;
import org.apache.tapestry5.http.services.Request;
import org.apache.tapestry5.ioc.annotations.Inject;

/**
 * Login page for user authentication.
 */
public class Login {

    @Inject
    private Request request;

    @Property
    private String username;

    @Property
    private String password;

    @Property
    private boolean rememberMe;

    @Property
    private String errorMessage;

    @Property
    private String logoutMessage;

    void onActivate() {
        // Check for error or logout parameters
        if (request.getParameter("error") != null) {
            errorMessage = "Invalid username or password. Please try again.";
        }
        if (request.getParameter("logout") != null) {
            logoutMessage = "You have been logged out successfully.";
        }
    }
}
