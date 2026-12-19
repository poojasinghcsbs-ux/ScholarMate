package com.scholarmate.service;

import com.scholarmate.dto.RenewalResponse;
import com.scholarmate.entity.ApplicationStatus;
import com.scholarmate.entity.Renewal;
import com.scholarmate.entity.RenewalStatus;
import com.scholarmate.entity.Scholarship;
import com.scholarmate.entity.ScholarshipApplication;
import com.scholarmate.entity.StudentProfile;
import com.scholarmate.exception.BadRequestException;
import com.scholarmate.exception.ConflictException;
import com.scholarmate.exception.ResourceNotFoundException;
import com.scholarmate.repository.RenewalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.Month;
import java.util.List;

/**
 * Renewable scholarships must be renewed every academic year. An award starts the cycle with the
 * next year's renewal; marking it renewed adds the year after.
 */
@Service
public class RenewalService {

    private final RenewalRepository repository;
    private final StudentProfileService profiles;
    private final ScholarshipService scholarships;
    private final Clock clock;

    public RenewalService(RenewalRepository repository, StudentProfileService profiles,
                          ScholarshipService scholarships, Clock clock) {
        this.repository = repository;
        this.profiles = profiles;
        this.scholarships = scholarships;
        this.clock = clock;
    }

    /**
     * Called when an application's status changes. Awarded and renewable: start the cycle.
     * Moved away from awarded (for example a mistake corrected): remove renewals not yet done.
     */
    @Transactional
    public void onStatusChange(ScholarshipApplication application, ApplicationStatus from, ApplicationStatus to) {
        if (to == ApplicationStatus.AWARDED && from != ApplicationStatus.AWARDED
                && application.getScholarship().isRenewable()
                && repository.findByApplicationId(application.getId()).isEmpty()) {
            LocalDate today = scholarships.today();
            int year = academicYearStart(today) + 1;
            repository.save(new Renewal(application, label(year), firstDueDate(application.getScholarship(), today),
                    clock.instant()));
        } else if (from == ApplicationStatus.AWARDED && to != ApplicationStatus.AWARDED) {
            List<Renewal> renewals = repository.findByApplicationId(application.getId());
            if (renewals.stream().noneMatch(r -> r.getStatus() == RenewalStatus.RENEWED)) {
                repository.deleteAll(renewals);
            }
        }
    }

    @Transactional(readOnly = true)
    public List<RenewalResponse> listForEmail(String email) {
        StudentProfile student = profiles.findByEmail(email);
        return repository.findByApplicationStudentIdOrderByDueOnAsc(student.getId()).stream()
                .map(RenewalResponse::from)
                .toList();
    }

    /** "I've renewed it": this year is done, and next year's renewal is added. */
    @Transactional
    public RenewalResponse markRenewedForEmail(Long id, LocalDate renewedOn, String email) {
        Renewal renewal = owned(id, email);
        if (renewal.getStatus() != RenewalStatus.DUE) {
            throw new ConflictException("This renewal is already closed.");
        }
        if (renewedOn.isAfter(scholarships.today())) {
            throw new BadRequestException("renewedOn", "The date you renewed can't be in the future.");
        }
        renewal.markRenewed(renewedOn);
        String next = label(Integer.parseInt(renewal.getAcademicYear().substring(0, 4)) + 1);
        if (!repository.existsByApplicationIdAndAcademicYear(renewal.getApplication().getId(), next)) {
            repository.save(new Renewal(renewal.getApplication(), next, renewal.getDueOn().plusYears(1), clock.instant()));
        }
        return RenewalResponse.from(renewal);
    }

    /** The student no longer renews this scholarship; no more reminders for it. */
    @Transactional
    public RenewalResponse stopForEmail(Long id, String email) {
        Renewal renewal = owned(id, email);
        if (renewal.getStatus() != RenewalStatus.DUE) {
            throw new ConflictException("This renewal is already closed.");
        }
        renewal.stop();
        return RenewalResponse.from(renewal);
    }

    private Renewal owned(Long id, String email) {
        StudentProfile student = profiles.findByEmail(email);
        return repository.findByIdAndApplicationStudentId(id, student.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Renewal not found."));
    }

    /** Indian academic years start in June: 10 Dec 2026 is in 2026-27, 10 Mar 2027 too. */
    static int academicYearStart(LocalDate date) {
        return date.getMonthValue() >= Month.JUNE.getValue() ? date.getYear() : date.getYear() - 1;
    }

    static String label(int startYear) {
        return startYear + "-" + String.format("%02d", (startYear + 1) % 100);
    }

    /**
     * Renewals usually open around when the scholarship's applications do, so the estimate is a
     * year after its last date, or a year from today if it has none (or it is long past).
     */
    static LocalDate firstDueDate(Scholarship s, LocalDate today) {
        LocalDate deadline = s.getDeadline();
        LocalDate due = deadline == null ? today.plusYears(1) : deadline.plusYears(1);
        return due.isAfter(today) ? due : today.plusYears(1);
    }
}
