package com.scholarmate.dto;

import java.util.List;

/**
 * Scholarships that aren't closed, grouped by how the student matches them.
 *
 * @param eligible meets every rule
 * @param maybe    fails nothing, but the profile is missing a value some rule needs
 * @param almost   misses exactly one rule, and it is a number (income, marks, year), not who they are
 */
public record RecommendationsResponse(
        int profileCompleted,
        int profileTotal,
        List<ScholarshipSummary> eligible,
        List<ScholarshipSummary> maybe,
        List<ScholarshipSummary> almost
) {
}
