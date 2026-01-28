package com.retirement;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main application entry point for the Employee Retirement Contribution Tracker.
 * Demonstrates Spring Boot integration with Tapestry and GWT.
 */
@SpringBootApplication
@EnableScheduling
public class RetirementApplication extends SpringBootServletInitializer {

    public static void main(String[] args) {
        SpringApplication.run(RetirementApplication.class, args);
    }
}
