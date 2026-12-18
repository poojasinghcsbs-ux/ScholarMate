package com.scholarmate.controller;

import com.scholarmate.dto.RecommendationsResponse;
import com.scholarmate.service.ScholarshipService;
import com.scholarmate.service.StudentProfileService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RecommendationController {

    private final ScholarshipService scholarships;
    private final StudentProfileService profiles;

    public RecommendationController(ScholarshipService scholarships, StudentProfileService profiles) {
        this.scholarships = scholarships;
        this.profiles = profiles;
    }

    @GetMapping("/api/students/me/recommendations")
    public RecommendationsResponse getMine(Authentication authentication) {
        return scholarships.recommend(profiles.findByEmail(authentication.getName()));
    }
}
