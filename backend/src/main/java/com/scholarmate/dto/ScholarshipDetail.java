package com.scholarmate.dto;

import com.scholarmate.entity.Scholarship;

import java.time.LocalDate;
import java.util.List;

/** Everything about one scholarship, for its details page. */
public record ScholarshipDetail(
        ScholarshipSummary summary,
        String description,
        String applyUrl,
        String sourceUrl,
        String renewalNotes,
        List<String> requiredDocuments,
        List<ScholarshipRuleResponse> rules
) {

    public static ScholarshipDetail from(Scholarship s, LocalDate today) {
        return new ScholarshipDetail(ScholarshipSummary.from(s, today), s.getDescription(), s.getApplyUrl(),
                s.getSourceUrl(), s.getRenewalNotes(), List.copyOf(s.getRequiredDocuments()),
                s.getRules().stream().map(ScholarshipRuleResponse::from).toList());
    }
}
