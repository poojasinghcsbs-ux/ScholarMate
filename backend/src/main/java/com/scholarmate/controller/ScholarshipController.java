package com.scholarmate.controller;

import com.scholarmate.dto.ScholarshipDetail;
import com.scholarmate.dto.ScholarshipSearch;
import com.scholarmate.dto.ScholarshipSort;
import com.scholarmate.dto.ScholarshipSummary;
import com.scholarmate.entity.EducationLevel;
import com.scholarmate.entity.ProviderType;
import com.scholarmate.entity.SocialCategory;
import com.scholarmate.entity.StudentProfile;
import com.scholarmate.service.ScholarshipService;
import com.scholarmate.service.StudentProfileService;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Open to guests. A signed-in student also gets their match with each scholarship. */
@RestController
@RequestMapping("/api/scholarships")
public class ScholarshipController {

    private final ScholarshipService service;
    private final StudentProfileService profiles;

    public ScholarshipController(ScholarshipService service, StudentProfileService profiles) {
        this.service = service;
        this.profiles = profiles;
    }

    @GetMapping
    public List<ScholarshipSummary> search(@RequestParam(required = false) String q,
                                           @RequestParam(required = false) EducationLevel level,
                                           @RequestParam(required = false) SocialCategory category,
                                           @RequestParam(required = false) String state,
                                           @RequestParam(required = false) ProviderType providerType,
                                           @RequestParam(defaultValue = "false") boolean openOnly,
                                           @RequestParam(defaultValue = "false") boolean eligibleOnly,
                                           @RequestParam(defaultValue = "DEADLINE") ScholarshipSort sort,
                                           Authentication authentication) {
        return service.search(new ScholarshipSearch(q, level, category, state, providerType, openOnly, eligibleOnly, sort),
                profileOf(authentication));
    }

    @GetMapping("/{slug}")
    public ScholarshipDetail get(@PathVariable String slug, Authentication authentication) {
        return service.getBySlug(slug, profileOf(authentication));
    }

    private StudentProfile profileOf(Authentication authentication) {
        boolean signedIn = authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
        return signedIn ? profiles.findByEmail(authentication.getName()) : null;
    }
}
