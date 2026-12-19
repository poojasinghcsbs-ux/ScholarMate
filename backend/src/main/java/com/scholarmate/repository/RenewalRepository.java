package com.scholarmate.repository;

import com.scholarmate.entity.Renewal;
import com.scholarmate.entity.RenewalStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RenewalRepository extends JpaRepository<Renewal, Long> {

    List<Renewal> findByApplicationStudentIdOrderByDueOnAsc(Long studentId);

    Optional<Renewal> findByIdAndApplicationStudentId(Long id, Long studentId);

    List<Renewal> findByApplicationId(Long applicationId);

    boolean existsByApplicationIdAndAcademicYear(Long applicationId, String academicYear);

    List<Renewal> findByStatusAndDueOnLessThanEqual(RenewalStatus status, LocalDate date);
}
