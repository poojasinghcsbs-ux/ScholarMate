package com.scholarmate.service;

import com.scholarmate.dto.ApplicationResponse;
import com.scholarmate.dto.CreateApplicationRequest;
import com.scholarmate.entity.ApplicationStatus;
import com.scholarmate.entity.ScholarshipApplication;
import com.scholarmate.entity.StudentProfile;
import com.scholarmate.exception.ConflictException;
import com.scholarmate.exception.ResourceNotFoundException;
import com.scholarmate.repository.ScholarshipApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Students reach only their own applications: the student is found from the login token. */
@Service
public class ScholarshipApplicationService {

    private final ScholarshipApplicationRepository repository;
    private final StudentProfileService studentProfileService;
    private final ScholarshipService scholarshipService;

    public ScholarshipApplicationService(ScholarshipApplicationRepository repository,
                                         StudentProfileService studentProfileService,
                                         ScholarshipService scholarshipService) {
        this.repository = repository;
        this.studentProfileService = studentProfileService;
        this.scholarshipService = scholarshipService;
    }

    @Transactional
    public ApplicationResponse createForEmail(CreateApplicationRequest request, String email) {
        StudentProfile student = studentProfileService.findByEmail(email);
        repository.findByStudentIdAndScholarshipId(student.getId(), request.scholarshipId())
                .ifPresent(existing -> {
                    throw new ConflictException("This scholarship is already in My Applications.");
                });
        ScholarshipApplication application = new ScholarshipApplication();
        application.setStudent(student);
        application.setScholarship(scholarshipService.find(request.scholarshipId()));
        application.setNotes(request.notes());
        application.setStatus(ApplicationStatus.PENDING);
        return ApplicationResponse.from(repository.save(application));
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> listForEmail(String email) {
        StudentProfile student = studentProfileService.findByEmail(email);
        return repository.findByStudentIdOrderByAppliedAtDesc(student.getId()).stream()
                .map(ApplicationResponse::from)
                .toList();
    }

    /** Admin only; the controller checks the role. */
    @Transactional
    public ApplicationResponse updateStatus(Long applicationId, ApplicationStatus status) {
        ScholarshipApplication application = repository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found."));
        application.setStatus(status);
        return ApplicationResponse.from(repository.save(application));
    }
}
