package com.scholarmate.dto;

import com.scholarmate.entity.ApplicationStatus;
import com.scholarmate.entity.ScholarshipApplication;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** One tracked application in the admin list. The student's name, but no contact details. */
public record AdminApplicationRow(Long id, Long studentId, String studentName, Long scholarshipId,
                                  String scholarshipSlug, String scholarshipTitle, ApplicationStatus status,
                                  LocalDate appliedOn, String referenceNumber, LocalDateTime updatedAt) {

    public static AdminApplicationRow from(ScholarshipApplication a) {
        return new AdminApplicationRow(a.getId(), a.getStudent().getId(), a.getStudent().getUser().getFullName(),
                a.getScholarship().getId(), a.getScholarship().getSlug(), a.getScholarship().getTitle(),
                a.getStatus(), a.getAppliedOn(), a.getReferenceNumber(), a.getUpdatedAt());
    }
}
