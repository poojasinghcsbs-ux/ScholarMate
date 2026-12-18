package com.scholarmate.eligibility;

import com.scholarmate.entity.RuleField;
import com.scholarmate.entity.Scholarship;
import com.scholarmate.entity.ScholarshipRule;
import com.scholarmate.entity.StudentProfile;
import com.scholarmate.eligibility.RuleCheck.Outcome;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;

/**
 * Checks a student profile against a scholarship's rules. It only reads the two objects it is
 * given, so the same profile and scholarship always give the same answer.
 *
 * <ul>
 *   <li>A must-meet rule the profile fails makes the student {@link MatchStatus#NOT_ELIGIBLE}.</li>
 *   <li>Otherwise, a must-meet rule the profile can't answer yet makes it {@link MatchStatus#MAYBE}.</li>
 *   <li>Otherwise the student is {@link MatchStatus#ELIGIBLE}. A scholarship's "only for" note
 *       can't be checked from a profile, so it is passed on as {@code toConfirm}.</li>
 * </ul>
 */
@Component
public class EligibilityEngine {

    public MatchResult evaluate(StudentProfile profile, Scholarship scholarship) {
        List<RuleCheck> checks = scholarship.getRules().stream().map(rule -> check(profile, rule)).toList();

        int totalWeight = checks.stream().mapToInt(RuleCheck::weight).sum();
        int metWeight = checks.stream().filter(c -> c.outcome() == Outcome.MET).mapToInt(RuleCheck::weight).sum();
        int score = totalWeight == 0 ? 100 : Math.round(100f * metWeight / totalWeight);

        MatchStatus status;
        if (checks.stream().anyMatch(c -> c.mustMeet() && c.outcome() == Outcome.NOT_MET)) {
            status = MatchStatus.NOT_ELIGIBLE;
        } else if (checks.stream().anyMatch(c -> c.mustMeet() && c.outcome() == Outcome.UNKNOWN)) {
            status = MatchStatus.MAYBE;
        } else {
            status = MatchStatus.ELIGIBLE;
        }
        return new MatchResult(status, score, checks, scholarship.getOnlyFor());
    }

    RuleCheck check(StudentProfile profile, ScholarshipRule rule) {
        Object actual = profile == null ? null : valueOf(profile, rule.getField());
        if (actual == null || (actual instanceof String text && text.isBlank())) {
            return result(rule, Outcome.UNKNOWN, null, "Add your " + noun(rule.getField()) + " to your profile.");
        }
        String yours = describe(rule.getField(), actual);
        boolean met = meets(rule, actual);
        return result(rule, met ? Outcome.MET : Outcome.NOT_MET, yours, met ? null : hint(rule, yours));
    }

    private static RuleCheck result(ScholarshipRule rule, Outcome outcome, String yours, String hint) {
        return new RuleCheck(rule.getLabel(), rule.getField(), outcome, rule.isMustMeet(), rule.getWeight(), yours, hint);
    }

    private static boolean meets(ScholarshipRule rule, Object actual) {
        List<String> values = rule.getValues();
        String text = String.valueOf(actual);
        return switch (rule.getOperator()) {
            case GTE -> number(actual).compareTo(new BigDecimal(values.get(0))) >= 0;
            case LTE -> number(actual).compareTo(new BigDecimal(values.get(0))) <= 0;
            case EQ -> values.get(0).equalsIgnoreCase(text);
            case IN -> values.stream().anyMatch(text::equalsIgnoreCase);
            case NOT_IN -> values.stream().noneMatch(text::equalsIgnoreCase);
            case BOOL -> actual.equals(Boolean.parseBoolean(values.get(0)));
        };
    }

    /** Why the rule fails, using the student's own value. The rule's label says what it needs. */
    private static String hint(ScholarshipRule rule, String yours) {
        String noun = noun(rule.getField());
        String limit = describe(rule.getField(), rule.getValues().get(0));
        return switch (rule.getOperator()) {
            case GTE -> "Needs " + limit + " or more; your " + noun + " is " + yours + ".";
            case LTE -> "Must be " + limit + " or less; your " + noun + " is " + yours + ".";
            case BOOL -> "Your profile says " + yours.toLowerCase(Locale.ROOT) + ".";
            case EQ, IN, NOT_IN -> "Your " + noun + " is " + yours + ".";
        };
    }

    private static Object valueOf(StudentProfile p, RuleField field) {
        return switch (field) {
            case EDUCATION_LEVEL -> p.getEducationLevel() == null ? null : p.getEducationLevel().name();
            case YEAR_OF_STUDY -> p.getYearOfStudy();
            case CGPA -> p.getCgpa();
            case CLASS10_PERCENTAGE -> p.getClass10Percentage();
            case CLASS12_PERCENTAGE -> p.getClass12Percentage();
            case CATEGORY -> p.getCategory() == null ? null : p.getCategory().name();
            case GENDER -> p.getGender() == null ? null : p.getGender().name();
            case DOMICILE_STATE -> p.getDomicileState();
            case HAS_DISABILITY -> p.getHasDisability();
            case MINORITY -> p.getMinority();
            case IS_BPL -> p.getBpl();
            case ANNUAL_FAMILY_INCOME -> p.getAnnualFamilyIncome();
        };
    }

    private static BigDecimal number(Object value) {
        return value instanceof BigDecimal d ? d : new BigDecimal(String.valueOf(value));
    }

    static String noun(RuleField field) {
        return switch (field) {
            case EDUCATION_LEVEL -> "course level";
            case YEAR_OF_STUDY -> "year of study";
            case CGPA -> "CGPA";
            case CLASS10_PERCENTAGE -> "Class 10 percentage";
            case CLASS12_PERCENTAGE -> "Class 12 percentage";
            case CATEGORY -> "category";
            case GENDER -> "gender";
            case DOMICILE_STATE -> "domicile state";
            case HAS_DISABILITY -> "disability status";
            case MINORITY -> "minority status";
            case IS_BPL -> "BPL card status";
            case ANNUAL_FAMILY_INCOME -> "family income";
        };
    }

    /** A profile or rule value as students read it: "₹4,50,000", "60%", "Undergraduate", "Yes". */
    static String describe(RuleField field, Object value) {
        String text = String.valueOf(value);
        return switch (field) {
            case ANNUAL_FAMILY_INCOME -> "₹" + indianGrouping(number(value).setScale(0, RoundingMode.HALF_UP).toPlainString());
            case CLASS10_PERCENTAGE, CLASS12_PERCENTAGE -> plain(number(value)) + "%";
            case CGPA -> plain(number(value));
            case YEAR_OF_STUDY -> "year " + text;
            case HAS_DISABILITY, MINORITY, IS_BPL -> Boolean.parseBoolean(text) ? "Yes" : "No";
            case EDUCATION_LEVEL -> switch (text) {
                case "CLASS_11_12" -> "Class 11-12";
                case "DOCTORATE" -> "PhD";
                default -> capitalise(text);
            };
            case GENDER, CATEGORY -> text.length() <= 3 ? text : capitalise(text);
            case DOMICILE_STATE -> text;
        };
    }

    private static String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    private static String capitalise(String code) {
        String lower = code.toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    /** 450000 → 4,50,000: the last three digits, then groups of two. */
    static String indianGrouping(String digits) {
        if (digits.length() <= 3) {
            return digits;
        }
        String head = digits.substring(0, digits.length() - 3);
        StringBuilder out = new StringBuilder(digits.substring(digits.length() - 3));
        while (!head.isEmpty()) {
            int cut = Math.max(0, head.length() - 2);
            out.insert(0, head.substring(cut) + ",");
            head = head.substring(0, cut);
        }
        return out.toString();
    }
}
