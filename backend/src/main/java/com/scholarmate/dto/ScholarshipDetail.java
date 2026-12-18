package com.scholarmate.dto;

import com.scholarmate.entity.Scholarship;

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

    /** {@code summary} carries the student's match when one is given. */
    public static ScholarshipDetail from(ScholarshipSummary summary, Scholarship s) {
        return new ScholarshipDetail(summary, s.getDescription(), s.getApplyUrl(),
                s.getSourceUrl(), s.getRenewalNotes(), List.copyOf(s.getRequiredDocuments()),
                s.getRules().stream().map(ScholarshipRuleResponse::from).toList());
    }
}
