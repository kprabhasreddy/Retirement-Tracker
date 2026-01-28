package com.retirement.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controller for home page routing.
 */
@Controller
public class HomeController {

    /**
     * Home page - redirects to dashboard if authenticated, otherwise shows index.
     */
    @GetMapping("/")
    public String home(Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated()
            && !authentication.getPrincipal().equals("anonymousUser")) {
            return "redirect:/dashboard.html";
        }
        return "redirect:/index.html";
    }

    /**
     * Login page redirect.
     */
    @GetMapping("/login")
    public String login() {
        return "redirect:/login.html";
    }

    /**
     * Dashboard redirect for authenticated users.
     */
    @GetMapping("/dashboard")
    public String dashboard() {
        return "redirect:/dashboard.html";
    }
}
