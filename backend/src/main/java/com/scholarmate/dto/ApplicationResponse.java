package com.scholarmate.dto;

import com.scholarmate.entity.ApplicationStatus;
import com.scholarmate.entity.ApplicationStatusChange;
import com.scholarmate.entity.ChecklistItem;
import com.scholarmate.entity.Role;
import com.scholarmate.entity.ScholarshipApplication;
import com.scholarmate.entity.StudentDocument;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** A tracked application with its checklist and status history. */
public record ApplicationResponse(
        Long id,
        ScholarshipSummary scholarship,
        String applyUrl,
        ApplicationStatus status,
        LocalDate appliedOn,
        String referenceNumber,
        String notes,
        LocalDateTime createdAt,
        List<Item> checklist,
        List<Change> history
) {

    /** {@code documentTitle} is the title of the attached locker document, if any. */
    public record Item(int position, String name, boolean ready, Long documentId, String documentTitle) {
    }

    /** {@code by} is STUDENT, ADMIN, or null when the account no longer exists. */
    public record Change(ApplicationStatus from, ApplicationStatus to, String by, Instant at) {
    }

    /**
     * @param documents the student's documents by id, to name attached ones
     */
    public static ApplicationResponse from(ScholarshipApplication a, LocalDate today, Map<Long, StudentDocument> documents) {
        List<Item> checklist = new ArrayList<>();
        for (int i = 0; i < a.getChecklist().size(); i++) {
            ChecklistItem item = a.getChecklist().get(i);
            StudentDocument doc = item.getDocumentId() == null ? null : documents.get(item.getDocumentId());
            checklist.add(new Item(i, item.getName(), item.isReady(), item.getDocumentId(),
                    doc == null ? null : doc.getTitle()));
        }
        List<Change> history = a.getHistory().stream().map(ApplicationResponse::change).toList();
        return new ApplicationResponse(a.getId(), ScholarshipSummary.from(a.getScholarship(), today),
                a.getScholarship().getApplyUrl(), a.getStatus(), a.getAppliedOn(), a.getReferenceNumber(),
                a.getNotes(), a.getCreatedAt(), checklist, history);
    }

    private static Change change(ApplicationStatusChange c) {
        String by = c.getChangedBy() == null ? null : c.getChangedBy().getRole() == Role.ADMIN ? "ADMIN" : "STUDENT";
        return new Change(c.getFromStatus(), c.getToStatus(), by, c.getChangedAt());
    }

    /** The status in words, as the app shows it. */
    public static String statusLabel(ApplicationStatus status) {
        return switch (status) {
            case PLANNED -> "Planning to apply";
            case APPLIED -> "Applied";
            case UNDER_REVIEW -> "Under review";
            case AWARDED -> "Awarded";
            case NOT_SELECTED -> "Not selected";
            case WITHDRAWN -> "Withdrawn";
        };
    }
}
