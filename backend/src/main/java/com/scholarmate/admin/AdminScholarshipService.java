package com.scholarmate.admin;

import com.scholarmate.dto.AdminScholarshipRequest;
import com.scholarmate.dto.AdminScholarshipResponse;
import com.scholarmate.dto.AdminScholarshipRow;
import com.scholarmate.dto.ScholarshipSummary;
import com.scholarmate.entity.Scholarship;
import com.scholarmate.entity.ScholarshipRule;
import com.scholarmate.exception.FormErrorsException;
import com.scholarmate.exception.ResourceNotFoundException;
import com.scholarmate.repository.ScholarshipApplicationRepository;
import com.scholarmate.repository.ScholarshipCounts;
import com.scholarmate.repository.ScholarshipRepository;
import com.scholarmate.service.ScholarshipService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Creating, editing, closing and reopening scholarships. Closing hides a scholarship from
 * students (and from reminders) without deleting it, so tracked applications keep their history.
 */
@Service
public class AdminScholarshipService {

    static final Pattern SLUG = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");
    static final int MAX_RULES = 20;
    static final int MAX_DOCUMENTS = 20;

    private final ScholarshipRepository scholarships;
    private final ScholarshipApplicationRepository applications;
    private final ScholarshipService scholarshipService;

    public AdminScholarshipService(ScholarshipRepository scholarships, ScholarshipApplicationRepository applications,
                                   ScholarshipService scholarshipService) {
        this.scholarships = scholarships;
        this.applications = applications;
        this.scholarshipService = scholarshipService;
    }

    @Transactional(readOnly = true)
    public List<AdminScholarshipRow> list() {
        LocalDate today = scholarshipService.today();
        Map<Long, Long> tracked = applications.countByScholarship().stream()
                .collect(Collectors.toMap(ScholarshipCounts::getScholarshipId, ScholarshipCounts::getTracked));
        return scholarships.findAllByOrderByTitleAsc().stream()
                .map(s -> new AdminScholarshipRow(s.getId(), s.getSlug(), s.getTitle(), s.getProvider(),
                        s.getDeadline(), ScholarshipSummary.statusOn(s, today), s.isActive(), s.getRules().size(),
                        tracked.getOrDefault(s.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminScholarshipResponse get(Long id) {
        return response(find(id));
    }

    @Transactional
    public AdminScholarshipResponse create(AdminScholarshipRequest request) {
        Scholarship s = new Scholarship();
        apply(s, request, null);
        return response(scholarships.saveAndFlush(s));
    }

    @Transactional
    public AdminScholarshipResponse update(Long id, AdminScholarshipRequest request) {
        Scholarship s = find(id);
        apply(s, request, id);
        return response(scholarships.saveAndFlush(s));
    }

    /** Hides it from students and stops its reminders; nothing is deleted. */
    @Transactional
    public AdminScholarshipResponse setActive(Long id, boolean active) {
        Scholarship s = find(id);
        s.setActive(active);
        return response(scholarships.saveAndFlush(s));
    }

    private Scholarship find(Long id) {
        return scholarships.findById(id).orElseThrow(() -> new ResourceNotFoundException("Scholarship not found."));
    }

    private AdminScholarshipResponse response(Scholarship s) {
        return AdminScholarshipResponse.from(s, scholarshipService.today(), applications.countByScholarshipId(s.getId()));
    }

    /** Checks the whole form, then copies it onto the scholarship. */
    private void apply(Scholarship s, AdminScholarshipRequest r, Long id) {
        Map<String, String> errors = new LinkedHashMap<>();
        String slug = text(r.slug());
        if (slug == null) {
            errors.put("slug", "Enter a short web name, e.g. pm-usp-csss.");
        } else if (slug.length() > 120 || !SLUG.matcher(slug).matches()) {
            errors.put("slug", "Use lowercase letters, numbers and single hyphens, up to 120 characters.");
        } else if (id == null ? scholarships.existsBySlug(slug) : scholarships.existsBySlugAndIdNot(slug, id)) {
            errors.put("slug", "Another scholarship already uses this web name.");
        }
        String title = required(errors, "title", r.title(), 200, "Enter the scholarship's name.");
        String provider = required(errors, "provider", r.provider(), 150, "Enter who offers it.");
        if (r.providerType() == null) {
            errors.put("providerType", "Choose the type of provider.");
        }
        String description = required(errors, "description", r.description(), 2000, "Describe who it is for.");
        String amountText = required(errors, "amountText", r.amountText(), 400, "Describe the amount.");
        if (r.amountValue() != null && (r.amountValue() < 0 || r.amountValue() > 100_000_000)) {
            errors.put("amountValue", "Enter a yearly amount from 0 to 10,00,00,000.");
        }
        if (r.opensOn() != null && r.deadline() != null && r.opensOn().isAfter(r.deadline())) {
            errors.put("deadline", "The last date can't be before the opening date.");
        }
        String applyUrl = url(errors, "applyUrl", r.applyUrl());
        String sourceUrl = url(errors, "sourceUrl", r.sourceUrl());
        String onlyFor = optional(errors, "onlyFor", r.onlyFor(), 300);
        boolean renewable = Boolean.TRUE.equals(r.renewable());
        String renewalNotes = optional(errors, "renewalNotes", r.renewalNotes(), 500);
        if (!renewable && renewalNotes != null) {
            errors.put("renewalNotes", "Only renewable scholarships have renewal notes.");
        }

        List<String> documents = new ArrayList<>();
        List<String> givenDocuments = r.requiredDocuments() == null ? List.of() : r.requiredDocuments();
        if (givenDocuments.size() > MAX_DOCUMENTS) {
            errors.put("requiredDocuments", "List at most " + MAX_DOCUMENTS + " documents.");
        }
        for (int i = 0; i < givenDocuments.size() && i < MAX_DOCUMENTS; i++) {
            String doc = text(givenDocuments.get(i));
            if (doc == null) {
                errors.put("requiredDocuments[" + i + "]", "Enter the document's name, or remove the line.");
            } else if (doc.length() > 200) {
                errors.put("requiredDocuments[" + i + "]", "Keep it under 200 characters.");
            } else if (documents.contains(doc)) {
                errors.put("requiredDocuments[" + i + "]", "This document is listed twice.");
            } else {
                documents.add(doc);
            }
        }

        List<ScholarshipRule> rules = new ArrayList<>();
        List<AdminScholarshipRequest.Rule> givenRules = r.rules() == null ? List.of() : r.rules();
        if (givenRules.size() > MAX_RULES) {
            errors.put("rules", "Use at most " + MAX_RULES + " rules.");
        }
        for (int i = 0; i < givenRules.size() && i < MAX_RULES; i++) {
            ScholarshipRule rule = rule(errors, "rules[" + i + "]", givenRules.get(i));
            if (rule != null) {
                rules.add(rule);
            }
        }

        if (!errors.isEmpty()) {
            throw new FormErrorsException(errors);
        }
        s.setSlug(slug);
        s.setTitle(title);
        s.setProvider(provider);
        s.setProviderType(r.providerType());
        s.setDescription(description);
        s.setAmountText(amountText);
        s.setAmountValue(r.amountValue());
        s.setOpensOn(r.opensOn());
        s.setDeadline(r.deadline());
        s.setApplyUrl(applyUrl);
        s.setSourceUrl(sourceUrl);
        s.setOnlyFor(onlyFor);
        s.setRenewable(renewable);
        s.setRenewalNotes(renewalNotes);
        s.setRequiredDocuments(documents);
        if (s.getId() != null && !s.getRules().isEmpty()) {
            // Delete the old rules first: the new ones reuse their positions, which are unique.
            s.setRules(List.of());
            scholarships.flush();
        }
        s.setRules(rules);
    }

    private static ScholarshipRule rule(Map<String, String> errors, String key, AdminScholarshipRequest.Rule r) {
        if (r == null || r.field() == null) {
            errors.put(key + ".field", "Choose what the rule checks.");
            return null;
        }
        if (r.operator() == null) {
            errors.put(key + ".operator", "Choose how it compares.");
            return null;
        }
        List<String> values = r.values() == null ? List.of()
                : r.values().stream().map(v -> v == null ? "" : v.trim()).toList();
        String problem = RuleCatalog.check(r.field(), r.operator(), values);
        if (problem != null) {
            errors.put(key + ".values", problem);
        }
        String label = text(r.label());
        if (label == null) {
            errors.put(key + ".label", "Write the rule as students will read it, e.g. \"Family income up to ₹2,50,000\".");
        } else if (label.length() > 200) {
            errors.put(key + ".label", "Keep it under 200 characters.");
        }
        int weight = r.weight() == null ? 1 : r.weight();
        if (weight < 1 || weight > 10) {
            errors.put(key + ".weight", "Use a weight from 1 to 10.");
        }
        if (problem != null || label == null || label.length() > 200 || weight < 1 || weight > 10) {
            return null;
        }
        ScholarshipRule rule = new ScholarshipRule(r.field(), r.operator(), values, label);
        rule.setMustMeet(r.mustMeet() == null || r.mustMeet());
        rule.setWeight(weight);
        return rule;
    }

    private static String required(Map<String, String> errors, String field, String value, int max, String missing) {
        String text = text(value);
        if (text == null) {
            errors.put(field, missing);
        } else if (text.length() > max) {
            errors.put(field, "Keep it under " + max + " characters.");
        }
        return text;
    }

    private static String optional(Map<String, String> errors, String field, String value, int max) {
        String text = text(value);
        if (text != null && text.length() > max) {
            errors.put(field, "Keep it under " + max + " characters.");
        }
        return text;
    }

    /** Only https links to a real host, so a "javascript:" or plain http link can't be saved. */
    static String url(Map<String, String> errors, String field, String value) {
        String text = text(value);
        if (text == null) {
            errors.put(field, "Enter the official link.");
            return null;
        }
        try {
            URI uri = new URI(text);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || !uri.getHost().contains(".")
                    || text.length() > 500) {
                errors.put(field, "Enter a full https:// link, up to 500 characters.");
            }
        } catch (URISyntaxException e) {
            errors.put(field, "Enter a full https:// link, up to 500 characters.");
        }
        return text;
    }

    private static String text(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
