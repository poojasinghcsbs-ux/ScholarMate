package com.scholarmate.dto;

import java.time.LocalDate;

/** One line of the admin scholarship list. */
public record AdminScholarshipRow(Long id, String slug, String title, String provider, LocalDate deadline,
                                  ScholarshipStatus status, boolean active, int rules, long trackedBy) {
}
