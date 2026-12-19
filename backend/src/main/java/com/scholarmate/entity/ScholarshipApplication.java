package com.scholarmate.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A scholarship a student is tracking. They apply on the official portal and record here what
 * happened; every status change is kept in {@link #getHistory()}.
 */
@Entity
@Table(name = "scholarship_applications",
        uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "scholarship_id"}))
public class ScholarshipApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "student_id")
    private StudentProfile student;

    @ManyToOne(optional = false)
    @JoinColumn(name = "scholarship_id")
    private Scholarship scholarship;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private ApplicationStatus status;

    /** The day the student applied on the portal. */
    @Column(name = "applied_on")
    private LocalDate appliedOn;

    @Column(name = "reference_number", length = 100)
    private String referenceNumber;

    @Column(length = 1000)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @ElementCollection
    @CollectionTable(name = "application_checklist_items", joinColumns = @JoinColumn(name = "application_id"))
    @OrderColumn(name = "position")
    private List<ChecklistItem> checklist = new ArrayList<>();

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("changedAt ASC, id ASC")
    private List<ApplicationStatusChange> history = new ArrayList<>();

    protected ScholarshipApplication() {
    }

    /** Starts as PLANNED with the scholarship's document list as its checklist. */
    public ScholarshipApplication(StudentProfile student, Scholarship scholarship, User addedBy, Instant now) {
        this.student = student;
        this.scholarship = scholarship;
        this.status = ApplicationStatus.PLANNED;
        scholarship.getRequiredDocuments().forEach(name -> checklist.add(new ChecklistItem(name)));
        history.add(new ApplicationStatusChange(this, null, status, addedBy, now));
    }

    /** Records the change in the history. Setting the same status again changes nothing. */
    public void changeStatus(ApplicationStatus newStatus, User changedBy, Instant now) {
        if (newStatus == status) {
            return;
        }
        history.add(new ApplicationStatusChange(this, status, newStatus, changedBy, now));
        status = newStatus;
    }

    /** @throws IndexOutOfBoundsException if there is no item at that position */
    public void updateChecklistItem(int position, boolean ready, Long documentId) {
        checklist.set(position, checklist.get(position).with(ready, documentId));
    }

    /** The document was deleted: items it was attached to are no longer ready. */
    public void detachDocument(Long documentId) {
        for (int i = 0; i < checklist.size(); i++) {
            if (documentId.equals(checklist.get(i).getDocumentId())) {
                checklist.set(i, checklist.get(i).with(false, null));
            }
        }
    }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public StudentProfile getStudent() { return student; }
    public Scholarship getScholarship() { return scholarship; }
    public ApplicationStatus getStatus() { return status; }
    public LocalDate getAppliedOn() { return appliedOn; }
    public void setAppliedOn(LocalDate appliedOn) { this.appliedOn = appliedOn; }
    public String getReferenceNumber() { return referenceNumber; }
    public void setReferenceNumber(String referenceNumber) { this.referenceNumber = referenceNumber; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public List<ChecklistItem> getChecklist() { return Collections.unmodifiableList(checklist); }
    public List<ApplicationStatusChange> getHistory() { return Collections.unmodifiableList(history); }
}
