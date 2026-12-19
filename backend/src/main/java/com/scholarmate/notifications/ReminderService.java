package com.scholarmate.notifications;

import com.scholarmate.dto.ScholarshipStatus;
import com.scholarmate.dto.ScholarshipSummary;
import com.scholarmate.eligibility.EligibilityEngine;
import com.scholarmate.eligibility.MatchStatus;
import com.scholarmate.entity.ApplicationStatus;
import com.scholarmate.entity.MatchAlert;
import com.scholarmate.entity.NotificationType;
import com.scholarmate.entity.Renewal;
import com.scholarmate.entity.RenewalStatus;
import com.scholarmate.entity.Role;
import com.scholarmate.entity.Scholarship;
import com.scholarmate.entity.ScholarshipApplication;
import com.scholarmate.entity.StudentProfile;
import com.scholarmate.repository.MatchAlertRepository;
import com.scholarmate.repository.RenewalRepository;
import com.scholarmate.repository.ScholarshipApplicationRepository;
import com.scholarmate.repository.ScholarshipRepository;
import com.scholarmate.repository.StudentProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * The daily job. Every reminder has a key naming its event, and a notification with the same key
 * is never created twice, so running the job again (or after a missed day) is safe: a missed
 * reminder is caught up the next day, and only the most recent one is sent.
 */
@Service
public class ReminderService {

    private static final Logger log = LoggerFactory.getLogger(ReminderService.class);

    /** Days before a last date when a reminder goes out. */
    static final int[] DEADLINE_DAYS = {30, 7, 1};
    /** Days before a renewal is due when a reminder goes out. */
    static final int[] RENEWAL_DAYS = {30, 7};
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    public record Summary(int deadlineReminders, int matchAlerts, int renewalReminders, int emailsRetried) {
    }

    private final ScholarshipApplicationRepository applications;
    private final ScholarshipRepository scholarships;
    private final StudentProfileRepository students;
    private final MatchAlertRepository matchAlerts;
    private final RenewalRepository renewals;
    private final EligibilityEngine engine;
    private final NotificationService notifications;
    private final Clock clock;
    private final TransactionTemplate transaction;

    public ReminderService(ScholarshipApplicationRepository applications, ScholarshipRepository scholarships,
                           StudentProfileRepository students, MatchAlertRepository matchAlerts,
                           RenewalRepository renewals, EligibilityEngine engine, NotificationService notifications,
                           Clock clock, PlatformTransactionManager transactions) {
        this.applications = applications;
        this.scholarships = scholarships;
        this.students = students;
        this.matchAlerts = matchAlerts;
        this.renewals = renewals;
        this.engine = engine;
        this.notifications = notifications;
        this.clock = clock;
        this.transaction = new TransactionTemplate(transactions);
    }

    /** Runs every part of the daily job for {@code today} (a date in India). */
    public Summary runDaily(LocalDate today) {
        Instant started = clock.instant();
        int deadlines = deadlineReminders(today);
        int matches = matchAlerts(today);
        int renewalCount = renewalReminders(today);
        int retried = notifications.retryUnsentEmails(started);
        Summary summary = new Summary(deadlines, matches, renewalCount, retried);
        log.info("Daily reminders for {}: {}", today, summary);
        return summary;
    }

    /** Applications still to be made, closing within 30 days: one reminder per threshold. */
    int deadlineReminders(LocalDate today) {
        List<Long> ids = inTransaction(() -> applications
                .findByStatusAndScholarshipDeadlineBetween(ApplicationStatus.PLANNED, today,
                        today.plusDays(DEADLINE_DAYS[0]))
                .stream().map(ScholarshipApplication::getId).toList());
        int sent = 0;
        for (Long id : ids) {
            sent += safely("deadline reminder for application " + id, () -> inTransaction(() -> {
                ScholarshipApplication a = applications.findById(id).orElse(null);
                // Closed by an admin: no reminders for it.
                if (a == null || a.getStatus() != ApplicationStatus.PLANNED || !a.getScholarship().isActive()) {
                    return 0;
                }
                Scholarship s = a.getScholarship();
                long daysLeft = ChronoUnit.DAYS.between(today, s.getDeadline());
                Integer threshold = threshold(daysLeft, DEADLINE_DAYS);
                if (threshold == null) {
                    return 0;
                }
                String when = daysLeft == 0 ? "today" : daysLeft == 1 ? "tomorrow" : "in " + daysLeft + " days";
                String title = "Last date " + when + ": " + s.getTitle();
                String body = "You planned to apply for " + s.getTitle() + ". Applications close on "
                        + DATE.format(s.getDeadline()) + ". Apply on the official portal, then mark it as applied "
                        + "in My Applications.";
                return notifications.notify(a.getStudent().getUser(), NotificationType.DEADLINE,
                        "deadline:" + id + ":" + threshold, shorten(title, 200), body, "/applications")
                        .isPresent() ? 1 : 0;
            }));
        }
        return sent;
    }

    /** Scholarships a student now qualifies for and hasn't been told about or tracked yet. */
    int matchAlerts(LocalDate today) {
        List<Long> open = inTransaction(() -> scholarships.findByActiveTrue().stream()
                .filter(s -> ScholarshipSummary.statusOn(s, today) != ScholarshipStatus.CLOSED)
                .map(Scholarship::getId).toList());
        List<Long> studentIds = inTransaction(() -> students.findAll().stream()
                .filter(p -> p.getUser().getRole() == Role.STUDENT)
                .map(StudentProfile::getId).toList());
        int sent = 0;
        for (Long studentId : studentIds) {
            sent += safely("match alert for student " + studentId, () -> inTransaction(() -> {
                StudentProfile profile = students.findById(studentId).orElse(null);
                if (profile == null) {
                    return 0;
                }
                Long userId = profile.getUser().getId();
                Set<Long> known = matchAlerts.findScholarshipIdsByUserId(userId);
                Set<Long> tracked = applications.findScholarshipIdsByStudentId(studentId);
                List<Scholarship> fresh = new ArrayList<>();
                for (Scholarship s : scholarships.findAllById(open)) {
                    if (!known.contains(s.getId()) && !tracked.contains(s.getId())
                            && engine.evaluate(profile, s).status() == MatchStatus.ELIGIBLE) {
                        fresh.add(s);
                    }
                }
                if (fresh.isEmpty()) {
                    return 0;
                }
                fresh.forEach(s -> matchAlerts.save(new MatchAlert(userId, s.getId(), clock.instant())));
                String title = fresh.size() == 1
                        ? "A new scholarship matches your profile"
                        : fresh.size() + " new scholarships match your profile";
                String names = String.join(", ", fresh.stream().limit(3).map(Scholarship::getTitle).toList())
                        + (fresh.size() > 3 ? " and " + (fresh.size() - 3) + " more" : "");
                String body = "You meet every condition we can check for " + names
                        + ". See them in Recommendations.";
                return notifications.notify(profile.getUser(), NotificationType.NEW_MATCH,
                        "match:" + today + ":" + fresh.get(0).getId(), title, shorten(body, 600), "/recommendations")
                        .isPresent() ? 1 : 0;
            }));
        }
        return sent;
    }

    /** Awarded scholarships due for renewal within 30 days, or overdue. */
    int renewalReminders(LocalDate today) {
        List<Long> ids = inTransaction(() -> renewals
                .findByStatusAndDueOnLessThanEqual(RenewalStatus.DUE, today.plusDays(RENEWAL_DAYS[0]))
                .stream().map(Renewal::getId).toList());
        int sent = 0;
        for (Long id : ids) {
            sent += safely("renewal reminder " + id, () -> inTransaction(() -> {
                Renewal r = renewals.findById(id).orElse(null);
                if (r == null || r.getStatus() != RenewalStatus.DUE) {
                    return 0;
                }
                long daysLeft = ChronoUnit.DAYS.between(today, r.getDueOn());
                Integer threshold = threshold(daysLeft, RENEWAL_DAYS);
                String key = "renewal:" + id + ":" + (threshold == null ? "overdue" : threshold);
                Scholarship s = r.getApplication().getScholarship();
                String title = (daysLeft < 0 ? "Renewal overdue: " : "Renewal due soon: ") + s.getTitle();
                String body = "Your " + r.getAcademicYear() + " renewal is expected around "
                        + DATE.format(r.getDueOn()) + ". Check the official portal for the renewal form"
                        + (s.getRenewalNotes() == null ? "" : " (" + s.getRenewalNotes() + ")")
                        + ", then mark it renewed in Renewal Tracking.";
                return notifications.notify(r.getApplication().getStudent().getUser(), NotificationType.RENEWAL, key,
                        shorten(title, 200), shorten(body, 600), "/renewals").isPresent() ? 1 : 0;
            }));
        }
        return sent;
    }

    /**
     * The nearest threshold the date has passed, e.g. 6 days left with thresholds 30, 7, 1 gives 7.
     * Null when it is further away than the first threshold, or already past.
     */
    static Integer threshold(long daysLeft, int[] thresholds) {
        if (daysLeft < 0) {
            return null;
        }
        Integer found = null;
        for (int t : thresholds) {
            if (daysLeft <= t) {
                found = t;
            }
        }
        return found;
    }

    private static String shorten(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }

    private <T> T inTransaction(Supplier<T> work) {
        return transaction.execute(status -> work.get());
    }

    /** One student's or application's failure is logged and doesn't stop the rest. */
    private int safely(String what, IntSupplier work) {
        try {
            return work.getAsInt();
        } catch (RuntimeException e) {
            log.warn("Skipped {}: {}", what, e.toString());
            return 0;
        }
    }
}
