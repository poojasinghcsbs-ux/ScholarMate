package com.scholarmate.controller;

import com.scholarmate.admin.AdminReportService;
import com.scholarmate.admin.AdminScholarshipService;
import com.scholarmate.admin.AnalyticsService;
import com.scholarmate.admin.RuleCatalog;
import com.scholarmate.dto.AdminApplicationRow;
import com.scholarmate.dto.AdminScholarshipRequest;
import com.scholarmate.dto.AdminScholarshipResponse;
import com.scholarmate.dto.AdminScholarshipRow;
import com.scholarmate.dto.AnalyticsResponse;
import com.scholarmate.entity.ApplicationStatus;
import com.scholarmate.service.ScholarshipService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;

/** The admin area. Every route needs the ADMIN role. */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminScholarshipService scholarships;
    private final AnalyticsService analytics;
    private final AdminReportService reports;
    private final ScholarshipService scholarshipService;

    public AdminController(AdminScholarshipService scholarships, AnalyticsService analytics,
                           AdminReportService reports, ScholarshipService scholarshipService) {
        this.scholarships = scholarships;
        this.analytics = analytics;
        this.reports = reports;
        this.scholarshipService = scholarshipService;
    }

    @GetMapping("/analytics")
    public AnalyticsResponse analytics() {
        return analytics.overview();
    }

    @GetMapping("/scholarships")
    public List<AdminScholarshipRow> listScholarships() {
        return scholarships.list();
    }

    @GetMapping("/scholarships/{id}")
    public AdminScholarshipResponse getScholarship(@PathVariable Long id) {
        return scholarships.get(id);
    }

    @PostMapping("/scholarships")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminScholarshipResponse createScholarship(@RequestBody AdminScholarshipRequest request) {
        return scholarships.create(request);
    }

    @PutMapping("/scholarships/{id}")
    public AdminScholarshipResponse updateScholarship(@PathVariable Long id, @RequestBody AdminScholarshipRequest request) {
        return scholarships.update(id, request);
    }

    /** Hides it from students; nothing is deleted. */
    @PostMapping("/scholarships/{id}/close")
    public AdminScholarshipResponse close(@PathVariable Long id) {
        return scholarships.setActive(id, false);
    }

    @PostMapping("/scholarships/{id}/reopen")
    public AdminScholarshipResponse reopen(@PathVariable Long id) {
        return scholarships.setActive(id, true);
    }

    /** The fields, operators and values the rule editor offers. */
    @GetMapping("/rule-options")
    public List<RuleCatalog.FieldSpec> ruleOptions() {
        return RuleCatalog.FIELDS;
    }

    @GetMapping("/applications")
    public List<AdminApplicationRow> applications(@RequestParam(required = false) ApplicationStatus status,
                                                  @RequestParam(required = false) Long scholarshipId) {
        return reports.applications(status, scholarshipId);
    }

    @GetMapping("/exports/{name}.csv")
    public ResponseEntity<String> export(@PathVariable String name) {
        String csv = switch (name) {
            case "applications" -> reports.applicationsCsv();
            case "students" -> reports.studentsCsv();
            case "scholarships" -> reports.scholarshipsCsv();
            default -> null;
        };
        if (csv == null) {
            return ResponseEntity.notFound().build();
        }
        String file = "scholarmate-" + name + "-" + scholarshipService.today() + ".csv";
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(file).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(csv);
    }
}
