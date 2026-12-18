package com.scholarmate.service;

import com.scholarmate.dto.DashboardResponse;
import com.scholarmate.entity.ApplicationStatus;
import com.scholarmate.repository.ScholarshipApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;

@Service
public class DashboardService {

    private static final int UPCOMING_LIMIT = 5;

    private final ScholarshipApplicationRepository applications;
    private final StudentProfileService students;
    private final Clock clock;

    public DashboardService(ScholarshipApplicationRepository applications,
                            StudentProfileService students,
                            Clock clock) {
        this.applications = applications;
        this.students = students;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DashboardResponse getForEmail(String email) {
        Long studentId = students.findByEmail(email).getId();
        var deadlines = applications
                .findByStudentIdAndScholarshipDeadlineGreaterThanEqualOrderByScholarshipDeadlineAsc(
                        studentId, LocalDate.now(clock.withZone(ScholarshipService.INDIA)))
                .stream()
                .limit(UPCOMING_LIMIT)
                .map(application -> new DashboardResponse.UpcomingDeadline(
                        application.getScholarship().getId(),
                        application.getScholarship().getTitle(),
                        application.getScholarship().getDeadline(),
                        application.getStatus().name()))
                .toList();
        return new DashboardResponse(
                applications.countByStudentId(studentId),
                applications.countByStudentIdAndStatus(studentId, ApplicationStatus.PENDING),
                applications.countByStudentIdAndStatus(studentId, ApplicationStatus.SUBMITTED),
                applications.countByStudentIdAndStatus(studentId, ApplicationStatus.APPROVED),
                applications.countByStudentIdAndStatus(studentId, ApplicationStatus.REJECTED),
                deadlines);
    }
}
