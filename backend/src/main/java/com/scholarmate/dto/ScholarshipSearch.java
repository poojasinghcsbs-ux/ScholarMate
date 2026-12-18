package com.scholarmate.dto;

import com.scholarmate.entity.EducationLevel;
import com.scholarmate.entity.ProviderType;
import com.scholarmate.entity.SocialCategory;

/**
 * Filters for the scholarship list. Every one is optional. A scholarship with no rule on a
 * field (for example no state rule) is open to everyone on that field, so it matches any
 * value of that filter. {@code eligibleOnly} and the MATCH sort need a signed-in student.
 */
public record ScholarshipSearch(
        String q,
        EducationLevel level,
        SocialCategory category,
        String state,
        ProviderType providerType,
        boolean openOnly,
        boolean eligibleOnly,
        ScholarshipSort sort
) {
}
