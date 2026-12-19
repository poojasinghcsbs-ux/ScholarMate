package com.scholarmate.dto;

import com.scholarmate.entity.ProviderType;
import com.scholarmate.entity.RuleField;
import com.scholarmate.entity.RuleOperator;
import com.scholarmate.entity.Scholarship;

import java.time.LocalDate;
import java.util.List;

/** Everything the admin form edits, plus whether the scholarship is shown to students. */
public record AdminScholarshipResponse(Long id, String slug, String title, String provider,
                                       ProviderType providerType, String description, String amountText,
                                       Long amountValue, LocalDate opensOn, LocalDate deadline, String applyUrl,
                                       String sourceUrl, String onlyFor, boolean renewable, String renewalNotes,
                                       List<String> requiredDocuments, List<Rule> rules, boolean active,
                                       ScholarshipStatus status, long trackedBy) {

    public record Rule(RuleField field, RuleOperator operator, List<String> values, String label, boolean mustMeet,
                       int weight) {
    }

    public static AdminScholarshipResponse from(Scholarship s, LocalDate today, long trackedBy) {
        return new AdminScholarshipResponse(s.getId(), s.getSlug(), s.getTitle(), s.getProvider(),
                s.getProviderType(), s.getDescription(), s.getAmountText(), s.getAmountValue(), s.getOpensOn(),
                s.getDeadline(), s.getApplyUrl(), s.getSourceUrl(), s.getOnlyFor(), s.isRenewable(),
                s.getRenewalNotes(), List.copyOf(s.getRequiredDocuments()),
                s.getRules().stream().map(r -> new Rule(r.getField(), r.getOperator(), r.getValues(), r.getLabel(),
                        r.isMustMeet(), r.getWeight())).toList(),
                s.isActive(), ScholarshipSummary.statusOn(s, today), trackedBy);
    }
}
