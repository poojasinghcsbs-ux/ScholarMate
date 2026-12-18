package com.scholarmate.controller;

import com.scholarmate.dto.ApplicationResponse;
import com.scholarmate.dto.CreateApplicationRequest;
import com.scholarmate.dto.UpdateApplicationStatusRequest;
import com.scholarmate.service.ScholarshipApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ScholarshipApplicationController {

    private final ScholarshipApplicationService service;

    public ScholarshipApplicationController(ScholarshipApplicationService service) {
        this.service = service;
    }

    @PostMapping("/api/students/me/applications")
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResponse create(@Valid @RequestBody CreateApplicationRequest request,
                                      Authentication authentication) {
        return service.createForEmail(request, authentication.getName());
    }

    @GetMapping("/api/students/me/applications")
    public List<ApplicationResponse> list(Authentication authentication) {
        return service.listForEmail(authentication.getName());
    }

    @PatchMapping("/api/applications/{applicationId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ApplicationResponse updateStatus(@PathVariable Long applicationId,
                                            @Valid @RequestBody UpdateApplicationStatusRequest request) {
        return service.updateStatus(applicationId, request.status());
    }
}
