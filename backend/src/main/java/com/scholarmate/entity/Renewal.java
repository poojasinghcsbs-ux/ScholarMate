package com.scholarmate.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;

/** One academic year's renewal of an awarded scholarship, e.g. 2027-28. */
@Entity
@Table(name = "renewals")
public class Renewal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private ScholarshipApplication application;

    @Column(name = "academic_year", nullable = false, length = 7)
    private String academicYear;

    /** When the renewal is expected to be due. An estimate: a year after the original last date. */
    @Column(name = "due_on", nullable = false)
    private LocalDate dueOn;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private RenewalStatus status = RenewalStatus.DUE;

    @Column(name = "renewed_on")
    private LocalDate renewedOn;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Renewal() {
    }

    public Renewal(ScholarshipApplication application, String academicYear, LocalDate dueOn, Instant createdAt) {
        this.application = application;
        this.academicYear = academicYear;
        this.dueOn = dueOn;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public ScholarshipApplication getApplication() { return application; }
    public String getAcademicYear() { return academicYear; }
    public LocalDate getDueOn() { return dueOn; }
    public RenewalStatus getStatus() { return status; }
    public LocalDate getRenewedOn() { return renewedOn; }
    public Instant getCreatedAt() { return createdAt; }

    public void markRenewed(LocalDate on) {
        status = RenewalStatus.RENEWED;
        renewedOn = on;
    }

    public void stop() {
        status = RenewalStatus.STOPPED;
    }
}
