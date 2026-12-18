package com.scholarmate.service;

import com.scholarmate.dto.ScholarshipSearch;
import com.scholarmate.dto.ScholarshipSort;
import com.scholarmate.dto.ScholarshipStatus;
import com.scholarmate.dto.ScholarshipSummary;
import com.scholarmate.dto.RecommendationsResponse;
import com.scholarmate.eligibility.EligibilityEngine;
import com.scholarmate.eligibility.MatchStatus;
import com.scholarmate.entity.EducationLevel;
import com.scholarmate.entity.Gender;
import com.scholarmate.entity.ProviderType;
import com.scholarmate.entity.RuleField;
import com.scholarmate.entity.RuleOperator;
import com.scholarmate.entity.Scholarship;
import com.scholarmate.entity.ScholarshipRule;
import com.scholarmate.entity.SocialCategory;
import com.scholarmate.entity.StudentProfile;
import com.scholarmate.entity.User;
import com.scholarmate.exception.LoginRequiredException;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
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
        service = new ScholarshipService(repository, new EligibilityEngine(), clock);
    }

    @Test
    @DisplayName("Today is the date in India, not in UTC")
    void todayIsIndianDate() {
        assertEquals(LocalDate.of(2026, 12, 20), service.today());
    }

    @Test
    @DisplayName("Default order: open soonest first, then upcoming, not announced, closed")
    void deadlineOrder() {
        List<ScholarshipSummary> results = guest(search(null, null, null, null, null, false, null));
        assertEquals(List.of("open-soonest", "open-ug", "upcoming", "not-announced", "closed"), slugs(results));
        assertEquals(2, results.get(0).daysLeft());
        assertEquals(ScholarshipStatus.CLOSED, results.get(4).status());
        assertNull(results.get(4).daysLeft());
    }

    @Test
    @DisplayName("A scholarship with no level rule matches every level")
    void levelFilter() {
        List<ScholarshipSummary> results = guest(search(null, EducationLevel.UNDERGRADUATE, null, null, null, false, null));
        assertEquals(List.of("open-soonest", "open-ug", "not-announced", "closed"), slugs(results));
    }

    @Test
    @DisplayName("Category and state filters look inside the rules")
    void categoryAndStateFilters() {
        assertEquals(List.of("open-soonest", "upcoming", "not-announced", "closed"),
                slugs(guest(search(null, null, SocialCategory.OBC, null, null, false, null))));
        assertEquals(List.of("open-ug", "upcoming", "not-announced", "closed"),
                slugs(guest(search(null, null, null, "Kerala", null, false, null))));
    }

    @Test
    @DisplayName("Open only, provider type and text search")
    void otherFilters() {
        assertEquals(List.of("open-soonest", "open-ug"), slugs(guest(search(null, null, null, null, null, true, null))));
        assertEquals(List.of("upcoming"), slugs(guest(search(null, null, null, null, ProviderType.PRIVATE, false, null))));
        assertEquals(List.of("open-ug", "closed"), slugs(guest(search("ENGINEER", null, null, null, null, false, null))));
        assertEquals(List.of("open-ug"), slugs(guest(search("merit engineers", null, null, null, null, false, null))));
    }

    @Test
    @DisplayName("Amount order puts amounts that depend on fees last")
    void amountOrder() {
        assertEquals(List.of("closed", "open-ug", "not-announced", "open-soonest", "upcoming"),
                slugs(guest(search(null, null, null, null, null, false, ScholarshipSort.AMOUNT))));
    }

    /** An SC girl from Madhya Pradesh studying for a degree, family income ₹3,00,000. */
    private static StudentProfile student() {
        StudentProfile p = new StudentProfile(new User("Priya", "priya@example.test", "hash"));
        p.setGender(Gender.FEMALE);
        p.setCategory(SocialCategory.SC);
        p.setDomicileState("Madhya Pradesh");
        p.setHasDisability(false);
        p.setEducationLevel(EducationLevel.UNDERGRADUATE);
        p.setAnnualFamilyIncome(300_000L);
        return p;
    }

    @Test
    @DisplayName("Guests can't ask for their matches")
    void matchNeedsLogin() {
        ScholarshipSearch eligibleOnly = new ScholarshipSearch(null, null, null, null, null, false, true, null);
        ScholarshipSearch byMatch = new ScholarshipSearch(null, null, null, null, null, false, false, ScholarshipSort.MATCH);
        assertThrows(LoginRequiredException.class, () -> service.search(eligibleOnly, null));
        assertThrows(LoginRequiredException.class, () -> service.search(byMatch, null));
        assertNull(guest(search(null, null, null, null, null, false, null)).get(0).match());
    }

    @Test
    @DisplayName("A signed-in student sees their match, can keep only eligible ones and sort by match")
    void signedInMatches() {
        ScholarshipSearch eligibleOnly = new ScholarshipSearch(null, null, null, null, null, false, true, null);
        assertEquals(List.of("open-soonest", "open-ug", "closed"), slugs(service.search(eligibleOnly, student())));

        ScholarshipSearch byMatch = new ScholarshipSearch(null, null, null, null, null, false, false, ScholarshipSort.MATCH);
        List<ScholarshipSummary> results = service.search(byMatch, student());
        assertEquals(List.of("open-soonest", "open-ug", "closed", "upcoming", "not-announced"), slugs(results));
        assertEquals(MatchStatus.NOT_ELIGIBLE, results.get(4).match().status());
    }

    @Test
    @DisplayName("Recommendations: eligible, maybe and just missed, never closed ones")
    void recommendations() {
        Scholarship lowIncome = scholarship("low-income", "Low Income Grant", 10_000L, null, LocalDate.of(2026, 12, 30),
                ProviderType.CENTRAL_GOVT, rule(RuleField.ANNUAL_FAMILY_INCOME, RuleOperator.LTE, "250000"));
        Scholarship merit = scholarship("merit", "Merit Award", 20_000L, null, LocalDate.of(2027, 1, 10),
                ProviderType.CENTRAL_GOVT, rule(RuleField.CLASS12_PERCENTAGE, RuleOperator.GTE, "60"));
        Scholarship boys = scholarship("boys", "Award for Boys", 5_000L, null, LocalDate.of(2026, 12, 28),
                ProviderType.PRIVATE, rule(RuleField.GENDER, RuleOperator.EQ, "MALE"));
        ScholarshipRepository repository = mock(ScholarshipRepository.class);
        when(repository.findByActiveTrue()).thenReturn(List.of(closed, upcoming, notAnnounced, openUg, openSoonest,
                lowIncome, merit, boys));
        service = new ScholarshipService(repository, new EligibilityEngine(), clock);

        RecommendationsResponse r = service.recommend(student());
        assertEquals(List.of("open-soonest", "open-ug"), slugs(r.eligible()));
        assertEquals(List.of("merit"), slugs(r.maybe()));
        assertEquals(List.of("low-income"), slugs(r.almost()));
        assertEquals("Must be ₹2,50,000 or less; your family income is ₹3,00,000.",
                r.almost().get(0).match().checks().get(0).hint());
        assertEquals(6, r.profileCompleted());
        assertEquals(13, r.profileTotal());
    }

    private List<ScholarshipSummary> guest(ScholarshipSearch search) {
        return service.search(search, null);
    }

    private static ScholarshipSearch search(String q, EducationLevel level, SocialCategory category, String state,
                                            ProviderType type, boolean openOnly, ScholarshipSort sort) {
        return new ScholarshipSearch(q, level, category, state, type, openOnly, false, sort);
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
