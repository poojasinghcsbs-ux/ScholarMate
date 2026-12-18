package com.scholarmate.controller;

import com.scholarmate.dto.StudentProfileRequest;
import com.scholarmate.dto.StudentProfileResponse;
import com.scholarmate.service.StudentProfileService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/students")
public class StudentProfileController {
    private final StudentProfileService service;
    public StudentProfileController(StudentProfileService service) { this.service = service; }
    @PostMapping("/profile") @ResponseStatus(HttpStatus.CREATED)
    public StudentProfileResponse create(@Valid @RequestBody StudentProfileRequest request, Authentication authentication) {
        return service.create(request, authentication.getName());
    }
    @GetMapping("/{studentId}/profile")
    public StudentProfileResponse get(@PathVariable Long studentId, Authentication authentication) {
        return service.get(studentId, authentication.getName());
    }
    @PutMapping("/{studentId}/profile")
    public StudentProfileResponse update(@PathVariable Long studentId, @Valid @RequestBody StudentProfileRequest request,
                                         Authentication authentication) {
        return service.update(studentId, request, authentication.getName());
    }
    @GetMapping("/profile/me")
    public StudentProfileResponse getMe(Authentication authentication) {
        return service.getForEmail(authentication.getName());
    }
    @PutMapping("/profile/me")
    public StudentProfileResponse updateMe(@Valid @RequestBody StudentProfileRequest request,
                                           Authentication authentication) {
        return service.updateForEmail(request, authentication.getName());
    }
}
