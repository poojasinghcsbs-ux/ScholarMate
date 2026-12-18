package com.scholarmate.dto;

import com.scholarmate.entity.RuleField;
import com.scholarmate.entity.RuleOperator;
import com.scholarmate.entity.Scholarship;
import com.scholarmate.entity.ScholarshipRule;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * A scholarship as shown in the list. {@code educationLevels}, {@code categories} and
 * {@code states} are empty when the scholarship has no rule on them (open to all).
 * {@code daysLeft} is set only while applications are open. {@code match} is set only for a
 * signed-in student.
 */
public record ScholarshipSummary(
        Long id,
        String slug,
        String title,
        String provider,
        String providerType,
        String amountText,
        Long amountValue,
        LocalDate opensOn,
        LocalDate deadline,
        ScholarshipStatus status,
        Long daysLeft,
        List<String> educationLevels,
        List<String> categories,
        List<String> states,
        List<String> requirements,
        String onlyFor,
        boolean renewable,
        MatchResponse match
) {

    public static ScholarshipSummary from(Scholarship s, LocalDate today) {
        ScholarshipStatus status = statusOn(s, today);
        Long daysLeft = status == ScholarshipStatus.OPEN ? ChronoUnit.DAYS.between(today, s.getDeadline()) : null;
        return new ScholarshipSummary(s.getId(), s.getSlug(), s.getTitle(), s.getProvider(), s.getProviderType().name(),
                s.getAmountText(), s.getAmountValue(), s.getOpensOn(), s.getDeadline(), status, daysLeft,
                allowed(s, RuleField.EDUCATION_LEVEL), allowed(s, RuleField.CATEGORY), allowed(s, RuleField.DOMICILE_STATE),
                s.getRules().stream().map(ScholarshipRule::getLabel).toList(), s.getOnlyFor(), s.isRenewable(), null);
    }

    public ScholarshipSummary withMatch(MatchResponse match) {
        return new ScholarshipSummary(id, slug, title, provider, providerType, amountText, amountValue, opensOn, deadline,
                status, daysLeft, educationLevels, categories, states, requirements, onlyFor, renewable, match);
    }

    public static ScholarshipStatus statusOn(Scholarship s, LocalDate today) {
        if (s.getDeadline() != null && s.getDeadline().isBefore(today)) {
            return ScholarshipStatus.CLOSED;
        }
        if (s.getOpensOn() != null && s.getOpensOn().isAfter(today)) {
            return ScholarshipStatus.UPCOMING;
        }
        return s.getDeadline() == null ? ScholarshipStatus.NOT_ANNOUNCED : ScholarshipStatus.OPEN;
    }

    /** The values an IN rule on this field allows, or an empty list when there is no such rule. */
    static List<String> allowed(Scholarship s, RuleField field) {
        return s.getRules().stream()
                .filter(r -> r.getField() == field && r.getOperator() == RuleOperator.IN)
                .findFirst()
                .map(ScholarshipRule::getValues)
                .orElse(List.of());
    }
}
