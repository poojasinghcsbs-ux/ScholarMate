package com.scholarmate.service;

import com.scholarmate.entity.ApplicationStatus;
import com.scholarmate.entity.Renewal;
import com.scholarmate.entity.RenewalStatus;
import com.scholarmate.entity.Scholarship;
import com.scholarmate.entity.ScholarshipApplication;
import com.scholarmate.entity.StudentProfile;
import com.scholarmate.entity.User;
import com.scholarmate.exception.BadRequestException;
import com.scholarmate.exception.ConflictException;
import com.scholarmate.repository.RenewalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** When renewals start, end and repeat. */
class RenewalServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 20);

    private final RenewalRepository repository = mock(RenewalRepository.class);
    private final StudentProfileService profiles = mock(StudentProfileService.class);
    private final ScholarshipService scholarships = mock(ScholarshipService.class);
    private RenewalService service;
    private StudentProfile student;
    private User user;

    @BeforeEach
    void setUp() {
        service = new RenewalService(repository, profiles, scholarships,
                Clock.fixed(Instant.parse("2026-12-20T03:00:00Z"), ZoneOffset.UTC));
        when(scholarships.today()).thenReturn(TODAY);
        user = new User("Priya Test", "priya@example.test", "hash");
        student = new StudentProfile(user);
        ReflectionTestUtils.setField(student, "id", 3L);
        when(profiles.findByEmail("priya@example.test")).thenReturn(student);
    }

    @Test
    void academicYearsStartInJune() {
        assertThat(RenewalService.academicYearStart(LocalDate.of(2026, 12, 10))).isEqualTo(2026);
        assertThat(RenewalService.academicYearStart(LocalDate.of(2027, 3, 10))).isEqualTo(2026);
        assertThat(RenewalService.academicYearStart(LocalDate.of(2027, 6, 1))).isEqualTo(2027);
        assertThat(RenewalService.label(2026)).isEqualTo("2026-27");
        assertThat(RenewalService.label(2099)).isEqualTo("2099-00");
    }

    @Test
    void firstDueDateIsAYearAfterTheLastDateButNeverInThePast() {
        assertThat(RenewalService.firstDueDate(scholarship(true, LocalDate.of(2026, 10, 31)), TODAY))
                .isEqualTo(LocalDate.of(2027, 10, 31));
        assertThat(RenewalService.firstDueDate(scholarship(true, null), TODAY)).isEqualTo(TODAY.plusYears(1));
        assertThat(RenewalService.firstDueDate(scholarship(true, LocalDate.of(2024, 1, 1)), TODAY))
                .isEqualTo(TODAY.plusYears(1));
    }

    @Test
    void anAwardOfARenewableScholarshipStartsNextYearsRenewal() {
        ScholarshipApplication a = application(scholarship(true, LocalDate.of(2026, 10, 31)));
        when(repository.findByApplicationId(5L)).thenReturn(List.of());

        service.onStatusChange(a, ApplicationStatus.APPLIED, ApplicationStatus.AWARDED);

        ArgumentCaptor<Renewal> saved = ArgumentCaptor.forClass(Renewal.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getAcademicYear()).isEqualTo("2027-28");
        assertThat(saved.getValue().getDueOn()).isEqualTo(LocalDate.of(2027, 10, 31));
        assertThat(saved.getValue().getStatus()).isEqualTo(RenewalStatus.DUE);
    }

    @Test
    void oneOffScholarshipsHaveNoRenewals() {
        service.onStatusChange(application(scholarship(false, null)), ApplicationStatus.APPLIED,
                ApplicationStatus.AWARDED);

        verify(repository, never()).save(any());
    }

    @Test
    void undoingAnAwardRemovesRenewalsNotYetDone() {
        ScholarshipApplication a = application(scholarship(true, null));
        List<Renewal> due = List.of(new Renewal(a, "2027-28", TODAY.plusYears(1), Instant.now()));
        when(repository.findByApplicationId(5L)).thenReturn(due);

        service.onStatusChange(a, ApplicationStatus.AWARDED, ApplicationStatus.UNDER_REVIEW);

        verify(repository).deleteAll(due);
    }

    @Test
    void undoingAnAwardKeepsHistoryOnceRenewed() {
        ScholarshipApplication a = application(scholarship(true, null));
        Renewal done = new Renewal(a, "2027-28", TODAY, Instant.now());
        done.markRenewed(TODAY);
        when(repository.findByApplicationId(5L)).thenReturn(List.of(done));

        service.onStatusChange(a, ApplicationStatus.AWARDED, ApplicationStatus.NOT_SELECTED);

        verify(repository, never()).deleteAll(any());
    }

    @Test
    void markingRenewedAddsTheFollowingYear() {
        Renewal r = owned(new Renewal(application(scholarship(true, null)), "2027-28", LocalDate.of(2027, 10, 31),
                Instant.now()));

        service.markRenewedForEmail(9L, TODAY, "priya@example.test");

        assertThat(r.getStatus()).isEqualTo(RenewalStatus.RENEWED);
        ArgumentCaptor<Renewal> next = ArgumentCaptor.forClass(Renewal.class);
        verify(repository).save(next.capture());
        assertThat(next.getValue().getAcademicYear()).isEqualTo("2028-29");
        assertThat(next.getValue().getDueOn()).isEqualTo(LocalDate.of(2028, 10, 31));
    }

    @Test
    void aRenewalDateCannotBeInTheFuture() {
        owned(new Renewal(application(scholarship(true, null)), "2027-28", TODAY, Instant.now()));

        assertThatThrownBy(() -> service.markRenewedForEmail(9L, TODAY.plusDays(1), "priya@example.test"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void aClosedRenewalCannotBeChangedAgain() {
        Renewal r = owned(new Renewal(application(scholarship(true, null)), "2027-28", TODAY, Instant.now()));
        r.stop();

        assertThatThrownBy(() -> service.markRenewedForEmail(9L, TODAY, "priya@example.test"))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> service.stopForEmail(9L, "priya@example.test"))
                .isInstanceOf(ConflictException.class);
    }

    private Renewal owned(Renewal r) {
        when(repository.findByIdAndApplicationStudentId(9L, 3L)).thenReturn(Optional.of(r));
        return r;
    }

    private ScholarshipApplication application(Scholarship s) {
        ScholarshipApplication a = new ScholarshipApplication(student, s, user, Instant.now());
        ReflectionTestUtils.setField(a, "id", 5L);
        return a;
    }

    private static Scholarship scholarship(boolean renewable, LocalDate deadline) {
        Scholarship s = new Scholarship();
        s.setTitle("Test scholarship");
        s.setRenewable(renewable);
        s.setDeadline(deadline);
        return s;
    }
}
