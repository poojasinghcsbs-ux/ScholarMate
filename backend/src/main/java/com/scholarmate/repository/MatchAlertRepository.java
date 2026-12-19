package com.scholarmate.repository;

import com.scholarmate.entity.MatchAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Set;

public interface MatchAlertRepository extends JpaRepository<MatchAlert, MatchAlert.Key> {

    @Query("SELECT a.id.scholarshipId FROM MatchAlert a WHERE a.id.userId = :userId")
    Set<Long> findScholarshipIdsByUserId(Long userId);
}
