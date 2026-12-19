package com.scholarmate.repository;

import com.scholarmate.entity.ApplicationStatus;
import com.scholarmate.entity.ScholarshipApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.Optional;

public interface ScholarshipApplicationRepository extends JpaRepository<ScholarshipApplication, Long> {
    List<ScholarshipApplication> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    Optional<ScholarshipApplication> findByIdAndStudentId(Long id, Long studentId);

    Optional<ScholarshipApplication> findByStudentIdAndScholarshipId(Long studentId, Long scholarshipId);

    long countByStudentId(Long studentId);

    long countByStudentIdAndStatusIn(Long studentId, Collection<ApplicationStatus> statuses);

    List<ScholarshipApplication> findByStudentIdAndStatusAndScholarshipDeadlineGreaterThanEqualOrderByScholarshipDeadlineAsc(
            Long studentId, ApplicationStatus status, LocalDate date);

    /** Applications still to be made whose last date falls between the two dates. */
    List<ScholarshipApplication> findByStatusAndScholarshipDeadlineBetween(ApplicationStatus status, LocalDate from,
                                                                          LocalDate to);

    @Query("SELECT a.scholarship.id FROM ScholarshipApplication a WHERE a.student.id = :studentId")
    Set<Long> findScholarshipIdsByStudentId(Long studentId);

    @Query("SELECT a.scholarship.id AS scholarshipId, COUNT(a) AS tracked FROM ScholarshipApplication a "
            + "GROUP BY a.scholarship.id")
    List<ScholarshipCounts> countByScholarship();

    long countByScholarshipId(Long scholarshipId);

    List<ScholarshipApplication> findAllByOrderByUpdatedAtDesc();
}
