package com.scholarmate.admin;

import com.scholarmate.dto.AdminScholarshipRequest;
import com.scholarmate.entity.ProviderType;
import com.scholarmate.entity.RuleField;
import com.scholarmate.entity.RuleOperator;
import com.scholarmate.exception.FormErrorsException;
import com.scholarmate.repository.ScholarshipApplicationRepository;
import com.scholarmate.repository.ScholarshipRepository;
import com.scholarmate.service.ScholarshipService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The admin scholarship form: every problem is reported at once, keyed by field. */
class AdminScholarshipValidationTest {

    private final ScholarshipRepository scholarships = mock(ScholarshipRepository.class);
    private final AdminScholarshipService service = new AdminScholarshipService(scholarships,
            mock(ScholarshipApplicationRepository.class), mock(ScholarshipService.class));

    @Test
    void anEmptyFormListsEveryRequiredField() {
        Map<String, String> errors = errors(new AdminScholarshipRequest(null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null));

        assertThat(errors).containsOnlyKeys("slug", "title", "provider", "providerType", "description",
                "amountText", "applyUrl", "sourceUrl");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Has-Capitals", "double--hyphen", "-leading", "spaces here", "under_score"})
    void slugsAreLowercaseWordsJoinedByHyphens(String slug) {
        assertThat(errors(valid(slug, List.of()))).containsKey("slug");
    }

    @Test
    void aSlugAlreadyInUseIsRefused() {
        when(scholarships.existsBySlug("taken")).thenReturn(true);
        assertThat(errors(valid("taken", List.of())))
                .containsEntry("slug", "Another scholarship already uses this web name.");
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://scholarships.gov.in", "javascript:alert(1)", "https://localhost/x", "not a url"})
    void linksMustBeHttpsToARealHost(String url) {
        AdminScholarshipRequest r = valid("ok", List.of());
        r = new AdminScholarshipRequest(r.slug(), r.title(), r.provider(), r.providerType(), r.description(),
                r.amountText(), r.amountValue(), r.opensOn(), r.deadline(), url, r.sourceUrl(), null, false, null,
                List.of(), List.of());
        assertThat(errors(r)).containsKey("applyUrl");
    }

    @Test
    void datesAmountsDocumentsAndRenewalNotesAreChecked() {
        AdminScholarshipRequest r = new AdminScholarshipRequest("ok", "Title", "Provider", ProviderType.PRIVATE,
                "For students", "₹10,000", -5L, LocalDate.of(2027, 2, 1), LocalDate.of(2027, 1, 1),
                "https://example.org/apply", "https://example.org", null, false, "Renew every June",
                List.of("Aadhaar", " ", "Aadhaar"), List.of());

        assertThat(errors(r)).containsOnlyKeys("amountValue", "deadline", "renewalNotes", "requiredDocuments[1]",
                "requiredDocuments[2]");
    }

    @Test
    void eachRuleIsCheckedAgainstTheCatalog() {
        List<AdminScholarshipRequest.Rule> rules = List.of(
                new AdminScholarshipRequest.Rule(RuleField.ANNUAL_FAMILY_INCOME, RuleOperator.LTE,
                        List.of("250000"), "Family income up to ₹2,50,000", true, 1),
                new AdminScholarshipRequest.Rule(null, RuleOperator.LTE, List.of("1"), "Something", true, 1),
                new AdminScholarshipRequest.Rule(RuleField.ANNUAL_FAMILY_INCOME, RuleOperator.LTE,
                        List.of("lots"), " ", true, 11));

        assertThat(errors(valid("ok", rules))).containsOnlyKeys("rules[1].field", "rules[2].values",
                "rules[2].label", "rules[2].weight");
    }

    @Test
    void atMostTwentyRules() {
        List<AdminScholarshipRequest.Rule> rules = Collections.nCopies(21, new AdminScholarshipRequest.Rule(
                RuleField.ANNUAL_FAMILY_INCOME, RuleOperator.LTE, List.of("250000"), "Income", true, 1));

        assertThat(errors(valid("ok", rules))).containsKey("rules");
    }

    @Test
    void urlCheckKeepsTheTrimmedLink() {
        Map<String, String> errors = new HashMap<>();
        assertThat(AdminScholarshipService.url(errors, "applyUrl", "  https://scholarships.gov.in  "))
                .isEqualTo("https://scholarships.gov.in");
        assertThat(errors).isEmpty();
    }

    private static AdminScholarshipRequest valid(String slug, List<AdminScholarshipRequest.Rule> rules) {
        return new AdminScholarshipRequest(slug, "Title", "Provider", ProviderType.PRIVATE, "For students",
                "₹10,000", 10_000L, null, LocalDate.of(2027, 1, 1), "https://example.org/apply",
                "https://example.org", null, false, null, List.of(), rules);
    }

    private Map<String, String> errors(AdminScholarshipRequest request) {
        FormErrorsException e = catchThrowableOfType(FormErrorsException.class, () -> service.create(request));
        return e == null ? Map.of() : e.getErrors();
    }
}
