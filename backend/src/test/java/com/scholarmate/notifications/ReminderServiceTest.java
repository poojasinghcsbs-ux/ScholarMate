package com.scholarmate.notifications;

import com.scholarmate.eligibility.EligibilityEngine;
import com.scholarmate.entity.ApplicationStatus;
import com.scholarmate.entity.Notification;
import com.scholarmate.entity.NotificationType;
import com.scholarmate.entity.Renewal;
import com.scholarmate.entity.RenewalStatus;
import com.scholarmate.entity.Role;
import com.scholarmate.entity.RuleField;
import com.scholarmate.entity.RuleOperator;
import com.scholarmate.entity.Scholarship;
import com.scholarmate.entity.ScholarshipApplication;
import com.scholarmate.entity.ScholarshipRule;
import com.scholarmate.entity.StudentProfile;
import com.scholarmate.entity.User;
import com.scholarmate.repository.MatchAlertRepository;
import com.scholarmate.repository.RenewalRepository;
import com.scholarmate.repository.ScholarshipApplicationRepository;
import com.scholarmate.repository.ScholarshipRepository;
import com.scholarmate.repository.StudentProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The daily reminder job, with every repository mocked: which reminders go out, and their keys. */
class ReminderServiceTest {

    private static final int[] STEPS = {30, 7, 1};
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 20);

    private final ScholarshipApplicationRepository applications = mock(ScholarshipApplicationRepository.class);
    private final ScholarshipRepository scholarships = mock(ScholarshipRepository.class);
    private final StudentProfileRepository students = mock(StudentProfileRepository.class);
    private final MatchAlertRepository matchAlerts = mock(MatchAlertRepository.class);
    private final RenewalRepository renewals = mock(RenewalRepository.class);
    private final NotificationService notifications = mock(NotificationService.class);
    private ReminderService service;
    private User user;
    private StudentProfile student;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-20T03:00:00Z"), ZoneOffset.UTC);
        // A mocked transaction manager: TransactionTemplate still runs the work.
        service = new ReminderService(applications, scholarships, students, matchAlerts, renewals,
                new EligibilityEngine(), notifications, clock, mock(PlatformTransactionManager.class));
        user = new User("Priya Test", "priya@example.test", "hash");
        user.setId(7L);
        user.setRole(Role.STUDENT);
        student = new StudentProfile(user);
        ReflectionTestUtils.setField(student, "id", 3L);
        when(notifications.notify(any(), any(), anyString(), anyString(), anyString(), anyString()))
                .thenReturn(Optional.of(mock(Notification.class)));
    }

    @Test
    void picksTheNearestStepAlreadyReached() {
        assertThat(ReminderService.threshold(31, STEPS)).isNull();
        assertThat(ReminderService.threshold(30, STEPS)).isEqualTo(30);
        assertThat(ReminderService.threshold(8, STEPS)).isEqualTo(30);
        assertThat(ReminderService.threshold(7, STEPS)).isEqualTo(7);
        assertThat(ReminderService.threshold(2, STEPS)).isEqualTo(7);
        assertThat(ReminderService.threshold(1, STEPS)).isEqualTo(1);
        assertThat(ReminderService.threshold(0, STEPS)).isEqualTo(1);
        assertThat(ReminderService.threshold(-1, STEPS)).isNull();
    }

    @Nested
    class Deadlines {

        @Test
        void remindsOncePerStepWithAKeyForThatStep() {
            ScholarshipApplication planned = application(11L, scholarship(1L, TODAY.plusDays(6), true));
            plannedClosingSoon(planned);

            assertThat(service.deadlineReminders(TODAY)).isEqualTo(1);
            verify(notifications).notify(eq(user), eq(NotificationType.DEADLINE), eq("deadline:11:7"),
                    eq("Last date in 6 days: Scholarship 1"), anyString(), eq("/applications"));
        }

        @Test
        void saysTodayAndTomorrow() {
            ScholarshipApplication today = application(11L, scholarship(1L, TODAY, true));
            ScholarshipApplication tomorrow = application(12L, scholarship(2L, TODAY.plusDays(1), true));
            plannedClosingSoon(today, tomorrow);

            assertThat(service.deadlineReminders(TODAY)).isEqualTo(2);
            verify(notifications).notify(any(), any(), eq("deadline:11:1"), eq("Last date today: Scholarship 1"),
                    anyString(), anyString());
            verify(notifications).notify(any(), any(), eq("deadline:12:1"), eq("Last date tomorrow: Scholarship 2"),
                    anyString(), anyString());
        }

        @Test
        void skipsScholarshipsClosedByAnAdmin() {
            plannedClosingSoon(application(11L, scholarship(1L, TODAY.plusDays(3), false)));

            assertThat(service.deadlineReminders(TODAY)).isZero();
            verify(notifications, never()).notify(any(), any(), anyString(), anyString(), anyString(), anyString());
        }

        @Test
        void skipsApplicationsAlreadyMade() {
            ScholarshipApplication applied = application(11L, scholarship(1L, TODAY.plusDays(3), true));
            applied.changeStatus(ApplicationStatus.APPLIED, user, Instant.now());
            plannedClosingSoon(applied);

            assertThat(service.deadlineReminders(TODAY)).isZero();
        }

        @Test
        void doesNotCountAReminderAlreadySent() {
            plannedClosingSoon(application(11L, scholarship(1L, TODAY.plusDays(3), true)));
            when(notifications.notify(any(), any(), anyString(), anyString(), anyString(), anyString()))
                    .thenReturn(Optional.empty());

            assertThat(service.deadlineReminders(TODAY)).isZero();
        }

        @Test
        void oneFailureDoesNotStopTheOthers() {
            ScholarshipApplication broken = application(11L, scholarship(1L, TODAY.plusDays(3), true));
            ScholarshipApplication fine = application(12L, scholarship(2L, TODAY.plusDays(3), true));
            plannedClosingSoon(broken, fine);
            when(applications.findById(11L)).thenThrow(new IllegalStateException("database hiccup"));

            assertThat(service.deadlineReminders(TODAY)).isEqualTo(1);
        }

        private void plannedClosingSoon(ScholarshipApplication... list) {
            when(applications.findByStatusAndScholarshipDeadlineBetween(ApplicationStatus.PLANNED, TODAY,
                    TODAY.plusDays(30))).thenReturn(List.of(list));
            for (ScholarshipApplication a : list) {
                when(applications.findById(a.getId())).thenReturn(Optional.of(a));
            }
        }
    }

    @Nested
    class Renewals {

        @Test
        void remindsAtThirtyAndSevenDaysThenWhenOverdue() {
            Renewal in20 = renewal(21L, TODAY.plusDays(20));
            Renewal in5 = renewal(22L, TODAY.plusDays(5));
            Renewal late = renewal(23L, TODAY.minusDays(2));
            dueSoon(in20, in5, late);

            assertThat(service.renewalReminders(TODAY)).isEqualTo(3);
            verify(notifications).notify(any(), eq(NotificationType.RENEWAL), eq("renewal:21:30"),
                    eq("Renewal due soon: Scholarship 1"), anyString(), eq("/renewals"));
            verify(notifications).notify(any(), any(), eq("renewal:22:7"), anyString(), anyString(), anyString());
            verify(notifications).notify(any(), any(), eq("renewal:23:overdue"), eq("Renewal overdue: Scholarship 1"),
                    anyString(), anyString());
        }

        @Test
        void skipsRenewalsAlreadyDoneOrStopped() {
            Renewal done = renewal(21L, TODAY.plusDays(5));
            done.markRenewed(TODAY);
            Renewal stopped = renewal(22L, TODAY.plusDays(5));
            stopped.stop();
            dueSoon(done, stopped);

            assertThat(service.renewalReminders(TODAY)).isZero();
        }

        private void dueSoon(Renewal... list) {
            when(renewals.findByStatusAndDueOnLessThanEqual(RenewalStatus.DUE, TODAY.plusDays(30)))
                    .thenReturn(List.of(list));
            for (Renewal r : list) {
                when(renewals.findById(r.getId())).thenReturn(Optional.of(r));
            }
        }

        private Renewal renewal(Long id, LocalDate due) {
            Scholarship s = scholarship(1L, TODAY.minusMonths(6), true);
            s.setRenewable(true);
            Renewal r = new Renewal(application(id + 100, s), "2027-28", due, Instant.now());
            ReflectionTestUtils.setField(r, "id", id);
            return r;
        }
    }

    @Nested
    class MatchAlerts {

        @Test
        void tellsOnceAboutNewMatchesOnlyAndNamesThem() {
            Scholarship fresh = scholarship(1L, TODAY.plusDays(40), true);
            Scholarship alreadyTold = scholarship(2L, TODAY.plusDays(40), true);
            Scholarship tracked = scholarship(3L, TODAY.plusDays(40), true);
            Scholarship notEligible = scholarship(4L, TODAY.plusDays(40), true);
            notEligible.setRules(List.of(new ScholarshipRule(RuleField.DOMICILE_STATE, RuleOperator.IN,
                    List.of("Kerala"), "Domicile of Kerala")));
            student.setDomicileState("Bihar");
            List<Scholarship> open = List.of(fresh, alreadyTold, tracked, notEligible);
            when(scholarships.findByActiveTrue()).thenReturn(open);
            when(scholarships.findAllById(List.of(1L, 2L, 3L, 4L))).thenReturn(open);
            when(students.findAll()).thenReturn(List.of(student));
            when(students.findById(3L)).thenReturn(Optional.of(student));
            when(matchAlerts.findScholarshipIdsByUserId(7L)).thenReturn(Set.of(2L));
            when(applications.findScholarshipIdsByStudentId(3L)).thenReturn(Set.of(3L));

            assertThat(service.matchAlerts(TODAY)).isEqualTo(1);
            verify(matchAlerts).save(any());
            verify(notifications).notify(eq(user), eq(NotificationType.NEW_MATCH), eq("match:2026-12-20:1"),
                    eq("A new scholarship matches your profile"), eq("You meet every condition we can check for "
                            + "Scholarship 1. See them in Recommendations."), eq("/recommendations"));
        }

        @Test
        void leavesAdminsOut() {
            user.setRole(Role.ADMIN);
            when(scholarships.findByActiveTrue()).thenReturn(List.of(scholarship(1L, TODAY.plusDays(40), true)));
            when(students.findAll()).thenReturn(List.of(student));

            assertThat(service.matchAlerts(TODAY)).isZero();
            verify(notifications, never()).notify(any(), any(), anyString(), anyString(), anyString(), anyString());
        }
    }

    private Scholarship scholarship(Long id, LocalDate deadline, boolean active) {
        Scholarship s = new Scholarship();
        ReflectionTestUtils.setField(s, "id", id);
        s.setSlug("scholarship-" + id);
        s.setTitle("Scholarship " + id);
        s.setDeadline(deadline);
        s.setActive(active);
        s.setRules(List.of());
        return s;
    }

    private ScholarshipApplication application(Long id, Scholarship s) {
        ScholarshipApplication a = new ScholarshipApplication(student, s, user, Instant.now());
        ReflectionTestUtils.setField(a, "id", id);
        return a;
    }
}
