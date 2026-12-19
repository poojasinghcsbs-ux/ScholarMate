package com.scholarmate.admin;

import com.scholarmate.dto.AdminApplicationRow;
import com.scholarmate.dto.ScholarshipSummary;
import com.scholarmate.dto.StudentProfileResponse;
import com.scholarmate.entity.ApplicationStatus;
import com.scholarmate.entity.Role;
import com.scholarmate.entity.Scholarship;
import com.scholarmate.entity.ScholarshipApplication;
import com.scholarmate.entity.StudentProfile;
import com.scholarmate.repository.ScholarshipApplicationRepository;
import com.scholarmate.repository.ScholarshipRepository;
import com.scholarmate.repository.StudentProfileRepository;
import com.scholarmate.service.ScholarshipService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The admin list of tracked applications, and the CSV exports. Exports carry no names, emails or
 * phone numbers: students appear only by their internal id.
 */
@Service
public class AdminReportService {

    private final ScholarshipApplicationRepository applications;
    private final StudentProfileRepository students;
    private final ScholarshipRepository scholarships;
    private final ScholarshipService scholarshipService;

    public AdminReportService(ScholarshipApplicationRepository applications, StudentProfileRepository students,
                              ScholarshipRepository scholarships, ScholarshipService scholarshipService) {
        this.applications = applications;
        this.students = students;
        this.scholarships = scholarships;
        this.scholarshipService = scholarshipService;
    }

    /** Newest change first; filtered by status and scholarship when given. */
    @Transactional(readOnly = true)
    public List<AdminApplicationRow> applications(ApplicationStatus status, Long scholarshipId) {
        return applications.findAllByOrderByUpdatedAtDesc().stream()
                .filter(a -> status == null || a.getStatus() == status)
                .filter(a -> scholarshipId == null || a.getScholarship().getId().equals(scholarshipId))
                .map(AdminApplicationRow::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public String applicationsCsv() {
        Csv csv = new Csv().row("application_id", "student_id", "scholarship", "scholarship_title", "status",
                "tracked_on", "applied_on", "last_change");
        for (ScholarshipApplication a : applications.findAllByOrderByUpdatedAtDesc()) {
            csv.row(a.getId(), a.getStudent().getId(), a.getScholarship().getSlug(), a.getScholarship().getTitle(),
                    a.getStatus().name(), a.getCreatedAt() == null ? null : a.getCreatedAt().toLocalDate(),
                    a.getAppliedOn(), a.getUpdatedAt() == null ? null : a.getUpdatedAt().toLocalDate());
        }
        return csv.toString();
    }

    @Transactional(readOnly = true)
    public String studentsCsv() {
        Map<Long, List<ScholarshipApplication>> byStudent = applications.findAll().stream()
                .collect(Collectors.groupingBy(a -> a.getStudent().getId()));
        Csv csv = new Csv().row("student_id", "joined_on", "education_level", "year_of_study", "category", "gender",
                "domicile_state", "profile_fields_filled", "applications_tracked", "applications_awarded");
        for (StudentProfile p : students.findAll()) {
            if (p.getUser().getRole() != Role.STUDENT) {
                continue;
            }
            List<ScholarshipApplication> own = byStudent.getOrDefault(p.getId(), List.of());
            csv.row(p.getId(),
                    p.getUser().getCreatedAt() == null ? null : p.getUser().getCreatedAt().toLocalDate(),
                    p.getEducationLevel() == null ? null : p.getEducationLevel().name(), p.getYearOfStudy(),
                    p.getCategory() == null ? null : p.getCategory().name(),
                    p.getGender() == null ? null : p.getGender().name(), p.getDomicileState(),
                    StudentProfileResponse.completedFields(p) + "/" + StudentProfileResponse.TOTAL_FIELDS,
                    own.size(), own.stream().filter(a -> a.getStatus() == ApplicationStatus.AWARDED).count());
        }
        return csv.toString();
    }

    @Transactional(readOnly = true)
    public String scholarshipsCsv() {
        LocalDate today = scholarshipService.today();
        Map<Long, List<ScholarshipApplication>> byScholarship = applications.findAll().stream()
                .collect(Collectors.groupingBy(a -> a.getScholarship().getId()));
        Csv csv = new Csv().row("scholarship", "title", "provider", "provider_type", "amount_per_year", "opens_on",
                "last_date", "status", "shown_to_students", "rules", "tracked", "awarded", "official_link");
        for (Scholarship s : scholarships.findAllByOrderByTitleAsc()) {
            List<ScholarshipApplication> apps = byScholarship.getOrDefault(s.getId(), List.of());
            csv.row(s.getSlug(), s.getTitle(), s.getProvider(), s.getProviderType().name(), s.getAmountValue(),
                    s.getOpensOn(), s.getDeadline(), ScholarshipSummary.statusOn(s, today).name(),
                    s.isActive() ? "yes" : "no", s.getRules().size(), apps.size(),
                    apps.stream().filter(a -> a.getStatus() == ApplicationStatus.AWARDED).count(), s.getApplyUrl());
        }
        return csv.toString();
    }
}
