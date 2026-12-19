package com.scholarmate.dto;

import java.util.List;

/**
 * Numbers for the admin overview. Groups are lists of (label, count) so the page can draw them
 * in the order given. Amounts are yearly, as the scholarships list them.
 */
public record AnalyticsResponse(Students students, Applications applications, Scholarships scholarships) {

    public record Count(String label, long count) {
    }

    public record Students(long total, long joinedLast30Days, long completeProfiles, int averageCompletionPercent,
                           List<Count> profileCompletion, List<Count> byCategory, List<Count> byState,
                           List<Count> byEducationLevel) {
    }

    /**
     * @param awardRatePercent awarded out of those with a result (awarded or not selected); null
     *                         until there is at least one result
     */
    public record Applications(long total, List<Count> byStatus, Integer awardRatePercent, long amountAwardedPerYear,
                               List<Count> mostTracked) {
    }

    public record Scholarships(long active, long closedByAdmin, long openNow, long closingIn30Days) {
    }
}
