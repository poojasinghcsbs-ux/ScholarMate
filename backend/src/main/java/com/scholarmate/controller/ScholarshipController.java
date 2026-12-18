package com.scholarmate.controller;

import com.scholarmate.dto.ScholarshipDetail;
import com.scholarmate.dto.ScholarshipSearch;
import com.scholarmate.dto.ScholarshipSort;
import com.scholarmate.dto.ScholarshipSummary;
import com.scholarmate.entity.EducationLevel;
import com.scholarmate.entity.ProviderType;
import com.scholarmate.entity.SocialCategory;
import com.scholarmate.service.ScholarshipService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/scholarships")
public class ScholarshipController {

    private final ScholarshipService service;

    public ScholarshipController(ScholarshipService service) {
        this.service = service;
    }

    @GetMapping
    public List<ScholarshipSummary> search(@RequestParam(required = false) String q,
                                           @RequestParam(required = false) EducationLevel level,
                                           @RequestParam(required = false) SocialCategory category,
                                           @RequestParam(required = false) String state,
                                           @RequestParam(required = false) ProviderType providerType,
                                           @RequestParam(defaultValue = "false") boolean openOnly,
                                           @RequestParam(defaultValue = "DEADLINE") ScholarshipSort sort) {
        return service.search(new ScholarshipSearch(q, level, category, state, providerType, openOnly, sort));
    }

    @GetMapping("/{slug}")
    public ScholarshipDetail get(@PathVariable String slug) {
        return service.getBySlug(slug);
    }
}
