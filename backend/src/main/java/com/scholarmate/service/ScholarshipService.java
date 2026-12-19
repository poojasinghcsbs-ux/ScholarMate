package com.scholarmate.service;

import com.scholarmate.dto.MatchResponse;
import com.scholarmate.dto.RecommendationsResponse;
import com.scholarmate.dto.ScholarshipDetail;
import com.scholarmate.dto.ScholarshipSearch;
import com.scholarmate.dto.ScholarshipSort;
import com.scholarmate.dto.ScholarshipStatus;
import com.scholarmate.dto.ScholarshipSummary;
import com.scholarmate.dto.StudentProfileResponse;
import com.scholarmate.eligibility.EligibilityEngine;
import com.scholarmate.eligibility.MatchResult;
import com.scholarmate.eligibility.MatchStatus;
import com.scholarmate.eligibility.RuleCheck;
import com.scholarmate.entity.RuleField;
import com.scholarmate.entity.RuleOperator;
import com.scholarmate.entity.Scholarship;
import com.scholarmate.entity.StudentProfile;
import com.scholarmate.exception.LoginRequiredException;
import com.scholarmate.exception.ResourceNotFoundException;
import com.scholarmate.repository.ScholarshipRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Search runs in memory over the active scholarships: there are a few hundred at most, and the
 * filters look inside each scholarship's rules, which is simpler and clearer here than in SQL.
 */
@Service
public class ScholarshipService {

    /** Deadlines are Indian dates, so "today" is the date in India. */
    static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");

    /** A miss on one of these can be close (a few marks, a little income), unlike a miss on who you are. */
    private static final Set<RuleField> NUMBER_FIELDS = Set.of(RuleField.YEAR_OF_STUDY, RuleField.CGPA,
            RuleField.CLASS10_PERCENTAGE, RuleField.CLASS12_PERCENTAGE, RuleField.ANNUAL_FAMILY_INCOME);

    private final ScholarshipRepository repository;
    private final EligibilityEngine engine;
    private final Clock clock;

    public ScholarshipService(ScholarshipRepository repository, EligibilityEngine engine, Clock clock) {
        this.repository = repository;
        this.engine = engine;
        this.clock = clock;
    }

    /**
     * @param profile the signed-in student's profile, or null for a guest. With a profile every
     *                result carries the student's match.
     */
    @Transactional(readOnly = true)
    public List<ScholarshipSummary> search(ScholarshipSearch search, StudentProfile profile) {
        ScholarshipSort sort = search.sort() == null ? ScholarshipSort.DEADLINE : search.sort();
        if (profile == null && (search.eligibleOnly() || sort == ScholarshipSort.MATCH)) {
            throw new LoginRequiredException("Log in to see the scholarships that match your profile.");
        }
        LocalDate today = today();
        return repository.findByActiveTrue().stream()
                .filter(matchesText(search.q()))
                .filter(allows(RuleField.EDUCATION_LEVEL, search.level() == null ? null : search.level().name()))
                .filter(allows(RuleField.CATEGORY, search.category() == null ? null : search.category().name()))
                .filter(allows(RuleField.DOMICILE_STATE, blankToNull(search.state())))
                .filter(s -> search.providerType() == null || s.getProviderType() == search.providerType())
                .map(s -> summary(s, today, profile))
                .filter(s -> !search.openOnly() || s.status() == ScholarshipStatus.OPEN)
                .filter(s -> !search.eligibleOnly() || s.match().status() == MatchStatus.ELIGIBLE)
                .sorted(order(sort))
                .toList();
    }

    /** @param profile the signed-in student's profile, or null for a guest */
    @Transactional(readOnly = true)
    public ScholarshipDetail getBySlug(String slug, StudentProfile profile) {
        Scholarship scholarship = repository.findBySlugAndActiveTrue(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Scholarship not found."));
        return ScholarshipDetail.from(summary(scholarship, today(), profile), scholarship);
    }

    /** Every scholarship that isn't closed, grouped by how the student matches it. */
    @Transactional(readOnly = true)
    public RecommendationsResponse recommend(StudentProfile profile) {
        LocalDate today = today();
        List<ScholarshipSummary> eligible = new ArrayList<>();
        List<ScholarshipSummary> maybe = new ArrayList<>();
        List<ScholarshipSummary> almost = new ArrayList<>();
        for (Scholarship s : repository.findByActiveTrue()) {
            ScholarshipSummary summary = ScholarshipSummary.from(s, today);
            if (summary.status() == ScholarshipStatus.CLOSED) {
                continue;
            }
            MatchResult match = engine.evaluate(profile, s);
            summary = summary.withMatch(MatchResponse.from(match));
            switch (match.status()) {
                case ELIGIBLE -> eligible.add(summary);
                case MAYBE -> maybe.add(summary);
                case NOT_ELIGIBLE -> {
                    if (justMissed(match)) {
                        almost.add(summary);
                    }
                }
            }
        }
        Comparator<ScholarshipSummary> byDeadline = order(ScholarshipSort.DEADLINE);
        // Open ones first. Within each, those with an "only for" condition suit fewer students, so they go last.
        eligible.sort(Comparator.comparing((ScholarshipSummary s) -> s.status().ordinal())
                .thenComparing(s -> s.onlyFor() != null)
                .thenComparing(byDeadline));
        maybe.sort(Comparator.comparing((ScholarshipSummary s) -> -s.match().score()).thenComparing(byDeadline));
        almost.sort(byDeadline);
        return new RecommendationsResponse(StudentProfileResponse.completedFields(profile),
                StudentProfileResponse.TOTAL_FIELDS, eligible, maybe, almost);
    }

    private static boolean justMissed(MatchResult match) {
        List<RuleCheck> failed = match.checks().stream()
                .filter(c -> c.mustMeet() && c.outcome() == RuleCheck.Outcome.NOT_MET)
                .toList();
        boolean nothingMissing = match.checks().stream().noneMatch(c -> c.outcome() == RuleCheck.Outcome.UNKNOWN);
        return failed.size() == 1 && nothingMissing && NUMBER_FIELDS.contains(failed.get(0).field());
    }

    private ScholarshipSummary summary(Scholarship s, LocalDate today, StudentProfile profile) {
        ScholarshipSummary summary = ScholarshipSummary.from(s, today);
        return profile == null ? summary : summary.withMatch(MatchResponse.from(engine.evaluate(profile, s)));
    }

    public Scholarship find(Long id) {
        return repository.findById(id)
                .filter(Scholarship::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Scholarship not found."));
    }

    public LocalDate today() {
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
            case MATCH -> Comparator.comparing((ScholarshipSummary s) -> s.match().status().ordinal())
                    .thenComparing(s -> -s.match().score())
                    .thenComparing(order(ScholarshipSort.DEADLINE));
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
