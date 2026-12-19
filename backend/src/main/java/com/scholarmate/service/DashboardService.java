package com.scholarmate.service;

import com.scholarmate.dto.DashboardResponse;
import com.scholarmate.entity.ApplicationStatus;
import com.scholarmate.repository.ScholarshipApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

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
        LocalDate today = LocalDate.now(clock.withZone(ScholarshipService.INDIA));
        var stillToApply = applications
                .findByStudentIdAndStatusAndScholarshipDeadlineGreaterThanEqualOrderByScholarshipDeadlineAsc(
                        studentId, ApplicationStatus.PLANNED, today)
                .stream()
                .limit(UPCOMING_LIMIT)
                .map(a -> new DashboardResponse.UpcomingDeadline(a.getId(), a.getScholarship().getId(),
                        a.getScholarship().getTitle(), a.getScholarship().getDeadline()))
                .toList();
        return new DashboardResponse(
                applications.countByStudentId(studentId),
                applications.countByStudentIdAndStatusIn(studentId, List.of(ApplicationStatus.PLANNED)),
                applications.countByStudentIdAndStatusIn(studentId,
                        List.of(ApplicationStatus.APPLIED, ApplicationStatus.UNDER_REVIEW)),
                applications.countByStudentIdAndStatusIn(studentId, List.of(ApplicationStatus.AWARDED)),
                stillToApply);
    }
}
