package com.scholarmate.dto;

import com.scholarmate.entity.Renewal;
import com.scholarmate.entity.RenewalStatus;
import com.scholarmate.entity.Scholarship;

import java.time.LocalDate;

public record RenewalResponse(Long id, Long applicationId, String scholarshipSlug, String scholarshipTitle,
                              String provider, String academicYear, LocalDate dueOn, RenewalStatus status,
                              LocalDate renewedOn, String renewalNotes, String applyUrl) {

    public static RenewalResponse from(Renewal r) {
        Scholarship s = r.getApplication().getScholarship();
        return new RenewalResponse(r.getId(), r.getApplication().getId(), s.getSlug(), s.getTitle(), s.getProvider(),
                r.getAcademicYear(), r.getDueOn(), r.getStatus(), r.getRenewedOn(), s.getRenewalNotes(), s.getApplyUrl());
    }
}
