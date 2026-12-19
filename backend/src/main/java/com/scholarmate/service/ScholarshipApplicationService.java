package com.scholarmate.service;

import com.scholarmate.dto.ApplicationResponse;
import com.scholarmate.dto.ChecklistUpdateRequest;
import com.scholarmate.dto.CreateApplicationRequest;
import com.scholarmate.dto.UpdateApplicationRequest;
import com.scholarmate.entity.ApplicationStatus;
import com.scholarmate.entity.NotificationType;
import com.scholarmate.notifications.NotificationService;
import com.scholarmate.entity.ScholarshipApplication;
import com.scholarmate.entity.StudentDocument;
import com.scholarmate.entity.StudentProfile;
import com.scholarmate.entity.User;
import com.scholarmate.exception.BadRequestException;
import com.scholarmate.exception.ConflictException;
import com.scholarmate.exception.ResourceNotFoundException;
import com.scholarmate.repository.ScholarshipApplicationRepository;
import com.scholarmate.repository.StudentDocumentRepository;
import com.scholarmate.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Applications a student tracks. Students reach only their own: the student comes from the login
 * token, and every lookup by id also checks the owner, answering 404 for anyone else's.
 */
@Service
public class ScholarshipApplicationService {

    private final ScholarshipApplicationRepository repository;
    private final StudentDocumentRepository documents;
    private final StudentProfileService profiles;
    private final ScholarshipService scholarships;
    private final UserRepository users;
    private final RenewalService renewals;
    private final NotificationService notifications;
    private final Clock clock;

    public ScholarshipApplicationService(ScholarshipApplicationRepository repository,
                                         StudentDocumentRepository documents,
                                         StudentProfileService profiles,
                                         ScholarshipService scholarships,
                                         UserRepository users,
                                         RenewalService renewals,
                                         NotificationService notifications,
                                         Clock clock) {
        this.repository = repository;
        this.documents = documents;
        this.profiles = profiles;
        this.scholarships = scholarships;
        this.users = users;
        this.renewals = renewals;
        this.notifications = notifications;
        this.clock = clock;
    }

    @Transactional
    public ApplicationResponse createForEmail(CreateApplicationRequest request, String email) {
        StudentProfile student = profiles.findByEmail(email);
        repository.findByStudentIdAndScholarshipId(student.getId(), request.scholarshipId())
                .ifPresent(existing -> {
                    throw new ConflictException("This scholarship is already in My Applications.");
                });
        ScholarshipApplication application = new ScholarshipApplication(student,
                scholarships.find(request.scholarshipId()), student.getUser(), clock.instant());
        application.setNotes(blankToNull(request.notes()));
        return toResponse(repository.saveAndFlush(application), student.getId());
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> listForEmail(String email) {
        StudentProfile student = profiles.findByEmail(email);
        Map<Long, StudentDocument> docs = documentsOf(student.getId());
        LocalDate today = scholarships.today();
        return repository.findByStudentIdOrderByCreatedAtDesc(student.getId()).stream()
                .map(a -> ApplicationResponse.from(a, today, docs))
                .toList();
    }

    @Transactional
    public ApplicationResponse updateForEmail(Long id, UpdateApplicationRequest request, String email) {
        StudentProfile student = profiles.findByEmail(email);
        ScholarshipApplication application = owned(id, student);
        if (request.appliedOn() != null && request.appliedOn().isAfter(scholarships.today())) {
            throw new BadRequestException("appliedOn", "The date you applied can't be in the future.");
        }
        ApplicationStatus before = application.getStatus();
        application.changeStatus(request.status(), student.getUser(), clock.instant());
        renewals.onStatusChange(application, before, request.status());
        application.setAppliedOn(request.appliedOn());
        application.setReferenceNumber(blankToNull(request.referenceNumber()));
        application.setNotes(blankToNull(request.notes()));
        return toResponse(repository.saveAndFlush(application), student.getId());
    }

    @Transactional
    public ApplicationResponse updateChecklistForEmail(Long id, int position, ChecklistUpdateRequest request,
                                                       String email) {
        StudentProfile student = profiles.findByEmail(email);
        ScholarshipApplication application = owned(id, student);
        if (position < 0 || position >= application.getChecklist().size()) {
            throw new ResourceNotFoundException("Checklist item not found.");
        }
        if (request.documentId() != null) {
            documents.findByIdAndStudentId(request.documentId(), student.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Document not found."));
        }
        application.updateChecklistItem(position, request.ready(), request.documentId());
        return toResponse(repository.saveAndFlush(application), student.getId());
    }

    /** Stops tracking: removes the application, its checklist and its history. */
    @Transactional
    public void deleteForEmail(Long id, String email) {
        StudentProfile student = profiles.findByEmail(email);
        repository.delete(owned(id, student));
    }

    /** Admin only; the controller checks the role. The change is recorded under the admin. */
    @Transactional
    public ApplicationResponse updateStatus(Long applicationId, ApplicationStatus status, String adminEmail) {
        ScholarshipApplication application = repository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found."));
        User admin = users.findByEmail(adminEmail).orElse(null);
        ApplicationStatus before = application.getStatus();
        application.changeStatus(status, admin, clock.instant());
        renewals.onStatusChange(application, before, status);
        if (before != status) {
            String title = application.getScholarship().getTitle();
            notifications.notify(application.getStudent().getUser(), NotificationType.STATUS,
                    "status:" + application.getId() + ":" + clock.millis(),
                    "Application update: " + ApplicationResponse.statusLabel(status),
                    "Your application for " + title + " is now marked \"" + ApplicationResponse.statusLabel(status)
                            + "\" by the ScholarMate team.",
                    "/applications");
        }
        return toResponse(repository.saveAndFlush(application), application.getStudent().getId());
    }

    private ScholarshipApplication owned(Long id, StudentProfile student) {
        return repository.findByIdAndStudentId(id, student.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Application not found."));
    }

    private ApplicationResponse toResponse(ScholarshipApplication application, Long studentId) {
        return ApplicationResponse.from(application, scholarships.today(), documentsOf(studentId));
    }

    private Map<Long, StudentDocument> documentsOf(Long studentId) {
        return documents.findByStudentIdOrderByUploadedAtDesc(studentId).stream()
                .collect(Collectors.toMap(StudentDocument::getId, Function.identity()));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
