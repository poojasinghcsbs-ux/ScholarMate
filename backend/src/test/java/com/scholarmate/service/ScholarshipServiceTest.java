package com.scholarmate.service;

import com.scholarmate.dto.ScholarshipSearch;
import com.scholarmate.dto.ScholarshipSort;
import com.scholarmate.dto.ScholarshipStatus;
import com.scholarmate.dto.ScholarshipSummary;
import com.scholarmate.entity.EducationLevel;
import com.scholarmate.entity.ProviderType;
import com.scholarmate.entity.RuleField;
import com.scholarmate.entity.RuleOperator;
import com.scholarmate.entity.Scholarship;
import com.scholarmate.entity.ScholarshipRule;
import com.scholarmate.entity.SocialCategory;
import com.scholarmate.repository.ScholarshipRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ScholarshipServiceTest {

    /** 19 Dec 2026, 20:00 UTC is already 20 Dec in India. */
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-19T20:00:00Z"), ZoneOffset.UTC);
    private ScholarshipService service;

    private final Scholarship openUg = scholarship("open-ug", "Merit Scholarship for Engineers", 50_000L,
            null, LocalDate.of(2026, 12, 31), ProviderType.CENTRAL_GOVT,
            rule(RuleField.EDUCATION_LEVEL, RuleOperator.IN, "UNDERGRADUATE"),
            rule(RuleField.CATEGORY, RuleOperator.IN, "SC", "ST"));
    private final Scholarship openSoonest = scholarship("open-soonest", "Girls in Science Award", 12_000L,
            LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 22), ProviderType.STATE_GOVT,
            rule(RuleField.DOMICILE_STATE, RuleOperator.IN, "Madhya Pradesh"));
    private final Scholarship upcoming = scholarship("upcoming", "Postgraduate Fellowship", null,
            LocalDate.of(2027, 1, 15), LocalDate.of(2027, 3, 31), ProviderType.PRIVATE,
            rule(RuleField.EDUCATION_LEVEL, RuleOperator.IN, "POSTGRADUATE"));
    private final Scholarship notAnnounced = scholarship("not-announced", "Disability Support Grant", 30_000L,
            null, null, ProviderType.CENTRAL_GOVT,
            rule(RuleField.HAS_DISABILITY, RuleOperator.BOOL, "true"));
    private final Scholarship closed = scholarship("closed", "Old Engineering Grant", 80_000L,
            null, LocalDate.of(2026, 12, 19), ProviderType.CENTRAL_GOVT);

    @BeforeEach
    void setUp() {
        ScholarshipRepository repository = mock(ScholarshipRepository.class);
        when(repository.findByActiveTrue()).thenReturn(List.of(closed, upcoming, notAnnounced, openUg, openSoonest));
        service = new ScholarshipService(repository, clock);
    }

    @Test
    @DisplayName("Today is the date in India, not in UTC")
    void todayIsIndianDate() {
        assertEquals(LocalDate.of(2026, 12, 20), service.today());
    }

    @Test
    @DisplayName("Default order: open soonest first, then upcoming, not announced, closed")
    void deadlineOrder() {
        List<ScholarshipSummary> results = service.search(search(null, null, null, null, null, false, null));
        assertEquals(List.of("open-soonest", "open-ug", "upcoming", "not-announced", "closed"), slugs(results));
        assertEquals(2, results.get(0).daysLeft());
        assertEquals(ScholarshipStatus.CLOSED, results.get(4).status());
        assertNull(results.get(4).daysLeft());
    }

    @Test
    @DisplayName("A scholarship with no level rule matches every level")
    void levelFilter() {
        List<ScholarshipSummary> results = service.search(search(null, EducationLevel.UNDERGRADUATE, null, null, null, false, null));
        assertEquals(List.of("open-soonest", "open-ug", "not-announced", "closed"), slugs(results));
    }

    @Test
    @DisplayName("Category and state filters look inside the rules")
    void categoryAndStateFilters() {
        assertEquals(List.of("open-soonest", "upcoming", "not-announced", "closed"),
                slugs(service.search(search(null, null, SocialCategory.OBC, null, null, false, null))));
        assertEquals(List.of("open-ug", "upcoming", "not-announced", "closed"),
                slugs(service.search(search(null, null, null, "Kerala", null, false, null))));
    }

    @Test
    @DisplayName("Open only, provider type and text search")
    void otherFilters() {
        assertEquals(List.of("open-soonest", "open-ug"), slugs(service.search(search(null, null, null, null, null, true, null))));
        assertEquals(List.of("upcoming"), slugs(service.search(search(null, null, null, null, ProviderType.PRIVATE, false, null))));
        assertEquals(List.of("open-ug", "closed"), slugs(service.search(search("ENGINEER", null, null, null, null, false, null))));
        assertEquals(List.of("open-ug"), slugs(service.search(search("merit engineers", null, null, null, null, false, null))));
    }

    @Test
    @DisplayName("Amount order puts amounts that depend on fees last")
    void amountOrder() {
        assertEquals(List.of("closed", "open-ug", "not-announced", "open-soonest", "upcoming"),
                slugs(service.search(search(null, null, null, null, null, false, ScholarshipSort.AMOUNT))));
    }

    private static ScholarshipSearch search(String q, EducationLevel level, SocialCategory category, String state,
                                            ProviderType type, boolean openOnly, ScholarshipSort sort) {
        return new ScholarshipSearch(q, level, category, state, type, openOnly, sort);
    }

    private static List<String> slugs(List<ScholarshipSummary> results) {
        return results.stream().map(ScholarshipSummary::slug).toList();
    }

    private static ScholarshipRule rule(RuleField field, RuleOperator op, String... values) {
        return new ScholarshipRule(field, op, List.of(values), field + " rule");
    }

    private static Scholarship scholarship(String slug, String title, Long amount, LocalDate opens, LocalDate deadline,
                                           ProviderType type, ScholarshipRule... rules) {
        Scholarship s = new Scholarship();
        s.setSlug(slug);
        s.setTitle(title);
        s.setProvider("Test provider");
        s.setProviderType(type);
        s.setDescription(title + " description");
        s.setAmountText(amount == null ? "Varies" : "₹" + amount);
        s.setAmountValue(amount);
        s.setOpensOn(opens);
        s.setDeadline(deadline);
        s.setRules(List.of(rules));
        return s;
    }
}
