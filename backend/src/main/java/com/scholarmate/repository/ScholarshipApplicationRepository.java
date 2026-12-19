package com.scholarmate.repository;

import com.scholarmate.entity.ApplicationStatus;
import com.scholarmate.entity.ScholarshipApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ScholarshipApplicationRepository extends JpaRepository<ScholarshipApplication, Long> {
    List<ScholarshipApplication> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    Optional<ScholarshipApplication> findByIdAndStudentId(Long id, Long studentId);

    Optional<ScholarshipApplication> findByStudentIdAndScholarshipId(Long studentId, Long scholarshipId);

    long countByStudentId(Long studentId);

    long countByStudentIdAndStatusIn(Long studentId, Collection<ApplicationStatus> statuses);

    List<ScholarshipApplication> findByStudentIdAndStatusAndScholarshipDeadlineGreaterThanEqualOrderByScholarshipDeadlineAsc(
            Long studentId, ApplicationStatus status, LocalDate date);
}
