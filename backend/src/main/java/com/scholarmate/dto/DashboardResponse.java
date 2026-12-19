package com.scholarmate.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Counts of the student's tracked applications, and the ones still to apply for whose last date
 * hasn't passed, closest first.
 */
public record DashboardResponse(long totalApplications, long plannedApplications, long appliedApplications,
                                long awardedApplications, List<UpcomingDeadline> upcomingDeadlines) {
    public record UpcomingDeadline(Long applicationId, Long scholarshipId, String scholarshipTitle, LocalDate deadline) {
    }
}
