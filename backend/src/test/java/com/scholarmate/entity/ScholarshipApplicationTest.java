package com.scholarmate.entity;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Status changes and the document checklist of one tracked application. */
class ScholarshipApplicationTest {

    private final User student = new User("Priya Test", "priya@example.test", "hash");
    private final User admin = new User("Team", "admin@example.test", "hash");

    @Test
    void startsPlannedWithItsChecklistAndHistory() {
        ScholarshipApplication a = application();

        assertThat(a.getStatus()).isEqualTo(ApplicationStatus.PLANNED);
        assertThat(a.getChecklist()).extracting(ChecklistItem::getName).containsExactly("Aadhaar", "Marksheet");
        assertThat(a.getHistory()).singleElement().satisfies(h -> {
            assertThat(h.getFromStatus()).isNull();
            assertThat(h.getToStatus()).isEqualTo(ApplicationStatus.PLANNED);
        });
    }

    @Test
    void everyChangeIsKeptWithWhoMadeIt() {
        ScholarshipApplication a = application();
        a.changeStatus(ApplicationStatus.APPLIED, student, Instant.parse("2026-12-01T10:00:00Z"));
        a.changeStatus(ApplicationStatus.AWARDED, admin, Instant.parse("2026-12-15T10:00:00Z"));

        assertThat(a.getHistory()).hasSize(3);
        ApplicationStatusChange last = a.getHistory().get(2);
        assertThat(last.getFromStatus()).isEqualTo(ApplicationStatus.APPLIED);
        assertThat(last.getToStatus()).isEqualTo(ApplicationStatus.AWARDED);
        assertThat(last.getChangedBy()).isSameAs(admin);
    }

    @Test
    void settingTheSameStatusAgainChangesNothing() {
        ScholarshipApplication a = application();
        a.changeStatus(ApplicationStatus.PLANNED, student, Instant.now());

        assertThat(a.getHistory()).hasSize(1);
    }

    @Test
    void deletingADocumentUnticksTheItemsItWasAttachedTo() {
        ScholarshipApplication a = application();
        a.updateChecklistItem(0, true, 42L);
        a.updateChecklistItem(1, true, null);

        a.detachDocument(42L);

        assertThat(a.getChecklist().get(0).isReady()).isFalse();
        assertThat(a.getChecklist().get(0).getDocumentId()).isNull();
        assertThat(a.getChecklist().get(1).isReady()).isTrue();
    }

    private ScholarshipApplication application() {
        Scholarship s = new Scholarship();
        s.setTitle("Test scholarship");
        s.setRequiredDocuments(List.of("Aadhaar", "Marksheet"));
        return new ScholarshipApplication(new StudentProfile(student), s, student, Instant.now());
    }
}
