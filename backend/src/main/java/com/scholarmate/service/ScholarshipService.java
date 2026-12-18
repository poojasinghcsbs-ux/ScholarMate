package com.scholarmate.service;

import com.scholarmate.dto.ScholarshipDetail;
import com.scholarmate.dto.ScholarshipSearch;
import com.scholarmate.dto.ScholarshipSort;
import com.scholarmate.dto.ScholarshipStatus;
import com.scholarmate.dto.ScholarshipSummary;
import com.scholarmate.entity.RuleField;
import com.scholarmate.entity.RuleOperator;
import com.scholarmate.entity.Scholarship;
import com.scholarmate.exception.ResourceNotFoundException;
import com.scholarmate.repository.ScholarshipRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Search runs in memory over the active scholarships: there are a few hundred at most, and the
 * filters look inside each scholarship's rules, which is simpler and clearer here than in SQL.
 */
@Service
public class ScholarshipService {

    /** Deadlines are Indian dates, so "today" is the date in India. */
    static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");

    private final ScholarshipRepository repository;
    private final Clock clock;

    public ScholarshipService(ScholarshipRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ScholarshipSummary> search(ScholarshipSearch search) {
        LocalDate today = today();
        return repository.findByActiveTrue().stream()
                .filter(matchesText(search.q()))
                .filter(allows(RuleField.EDUCATION_LEVEL, search.level() == null ? null : search.level().name()))
                .filter(allows(RuleField.CATEGORY, search.category() == null ? null : search.category().name()))
                .filter(allows(RuleField.DOMICILE_STATE, blankToNull(search.state())))
                .filter(s -> search.providerType() == null || s.getProviderType() == search.providerType())
                .map(s -> ScholarshipSummary.from(s, today))
                .filter(s -> !search.openOnly() || s.status() == ScholarshipStatus.OPEN)
                .sorted(order(search.sort() == null ? ScholarshipSort.DEADLINE : search.sort()))
                .toList();
    }

    @Transactional(readOnly = true)
    public ScholarshipDetail getBySlug(String slug) {
        Scholarship scholarship = repository.findBySlugAndActiveTrue(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Scholarship not found."));
        return ScholarshipDetail.from(scholarship, today());
    }

    public Scholarship find(Long id) {
        return repository.findById(id)
                .filter(Scholarship::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Scholarship not found."));
    }

    LocalDate today() {
        return LocalDate.now(clock.withZone(INDIA));
    }

    /** Every word must appear in the title, provider or description. */
    private static Predicate<Scholarship> matchesText(String q) {
        if (q == null || q.isBlank()) {
            return s -> true;
        }
        List<String> words = Arrays.stream(q.toLowerCase(Locale.ROOT).trim().split("\\s+")).toList();
        return s -> {
            String text = (s.getTitle() + " " + s.getProvider() + " " + s.getDescription()).toLowerCase(Locale.ROOT);
            return words.stream().allMatch(text::contains);
        };
    }

    /** No rule on the field means open to all; an IN rule must list the value. */
    private static Predicate<Scholarship> allows(RuleField field, String value) {
        if (value == null) {
            return s -> true;
        }
        return s -> s.getRules().stream()
                .filter(r -> r.getField() == field && r.getOperator() == RuleOperator.IN)
                .allMatch(r -> r.getValues().contains(value));
    }

    private static Comparator<ScholarshipSummary> order(ScholarshipSort sort) {
        Comparator<ScholarshipSummary> byTitle = Comparator.comparing(ScholarshipSummary::title, String.CASE_INSENSITIVE_ORDER);
        return switch (sort) {
            case TITLE -> byTitle;
            case AMOUNT -> Comparator.comparing(ScholarshipSummary::amountValue,
                    Comparator.nullsLast(Comparator.reverseOrder())).thenComparing(byTitle);
            case DEADLINE -> Comparator.comparing((ScholarshipSummary s) -> s.status().ordinal())
                    .thenComparing(s -> s.status() == ScholarshipStatus.UPCOMING ? s.opensOn() : s.deadline(),
                            Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(byTitle);
        };
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
