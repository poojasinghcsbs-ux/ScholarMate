package com.scholarmate.controller;

import com.scholarmate.dto.StudentProfileRequest;
import com.scholarmate.dto.StudentProfileResponse;
import com.scholarmate.service.StudentProfileService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/students/me/profile")
public class StudentProfileController {

    private final StudentProfileService service;

    public StudentProfileController(StudentProfileService service) {
        this.service = service;
    }

    @GetMapping
    public StudentProfileResponse get(Authentication authentication) {
        return service.getForEmail(authentication.getName());
    }

    @PutMapping
    public StudentProfileResponse update(@Valid @RequestBody StudentProfileRequest request,
                                         Authentication authentication) {
        return service.updateForEmail(request, authentication.getName());
    }
}
