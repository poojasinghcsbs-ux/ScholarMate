package com.scholarmate.controller;

import com.scholarmate.dto.ApplicationResponse;
import com.scholarmate.dto.CreateApplicationRequest;
import com.scholarmate.dto.UpdateApplicationStatusRequest;
import com.scholarmate.service.ScholarshipApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class ScholarshipApplicationController {
    private final ScholarshipApplicationService service;
    public ScholarshipApplicationController(ScholarshipApplicationService service) { this.service = service; }
    @PostMapping("/api/students/{studentId}/applications") @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResponse create(@PathVariable Long studentId, @Valid @RequestBody CreateApplicationRequest request,
                                      Authentication authentication) {
        return service.create(studentId, request, authentication.getName());
    }
    @GetMapping("/api/students/{studentId}/applications")
    public List<ApplicationResponse> list(@PathVariable Long studentId, Authentication authentication) {
        return service.listForStudent(studentId, authentication.getName());
    }
    @PatchMapping("/api/applications/{applicationId}/status")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public ApplicationResponse updateStatus(@PathVariable Long applicationId, @Valid @RequestBody UpdateApplicationStatusRequest request) {
        return service.updateStatus(applicationId, request.status());
    }
    @PostMapping("/api/students/me/applications")
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResponse createForMe(@Valid @RequestBody CreateApplicationRequest request,
                                           Authentication authentication) {
        return service.createForEmail(request, authentication.getName());
    }
    @GetMapping("/api/students/me/applications")
    public List<ApplicationResponse> listForMe(Authentication authentication) {
        return service.listForEmail(authentication.getName());
    }
}
