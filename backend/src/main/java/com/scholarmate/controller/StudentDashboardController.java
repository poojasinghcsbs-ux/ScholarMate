package com.scholarmate.controller;

import com.scholarmate.dto.DashboardResponse;
import com.scholarmate.service.DashboardService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StudentDashboardController {
    private final DashboardService service;

    public StudentDashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping("/api/students/me/dashboard")
    public DashboardResponse getMe(Authentication authentication) {
        return service.getForEmail(authentication.getName());
    }
}
