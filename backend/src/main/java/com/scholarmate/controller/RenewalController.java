package com.scholarmate.controller;

import com.scholarmate.dto.RenewalResponse;
import com.scholarmate.dto.RenewedRequest;
import com.scholarmate.service.RenewalService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Renewals of the signed-in student's awarded scholarships. */
@RestController
@RequestMapping("/api/students/me/renewals")
public class RenewalController {

    private final RenewalService renewals;

    public RenewalController(RenewalService renewals) {
        this.renewals = renewals;
    }

    @GetMapping
    public List<RenewalResponse> list(Authentication auth) {
        return renewals.listForEmail(auth.getName());
    }

    /** "I've renewed it": closes this year and adds next year's renewal. */
    @PostMapping("/{id}/renewed")
    public RenewalResponse renewed(@PathVariable Long id, @Valid @RequestBody RenewedRequest request,
                                   Authentication auth) {
        return renewals.markRenewedForEmail(id, request.renewedOn(), auth.getName());
    }

    /** No longer renewing this scholarship. */
    @PostMapping("/{id}/stop")
    public RenewalResponse stop(@PathVariable Long id, Authentication auth) {
        return renewals.stopForEmail(id, auth.getName());
    }
}
