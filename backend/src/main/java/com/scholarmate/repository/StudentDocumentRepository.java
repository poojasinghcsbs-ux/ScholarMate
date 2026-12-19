package com.scholarmate.repository;

import com.scholarmate.entity.StudentDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentDocumentRepository extends JpaRepository<StudentDocument, Long> {
    List<StudentDocument> findByStudentIdOrderByUploadedAtDesc(Long studentId);

    Optional<StudentDocument> findByIdAndStudentId(Long id, Long studentId);

    long countByStudentId(Long studentId);
}
