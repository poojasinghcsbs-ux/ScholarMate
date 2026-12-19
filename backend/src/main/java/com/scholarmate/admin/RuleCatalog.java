package com.scholarmate.admin;

import com.scholarmate.entity.EducationLevel;
import com.scholarmate.entity.Gender;
import com.scholarmate.entity.RuleField;
import com.scholarmate.entity.RuleOperator;
import com.scholarmate.entity.SocialCategory;
import com.scholarmate.validation.IndianStates;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What each rule field accepts: its kind, the operators that make sense for it, and its values.
 * The admin rule editor is built from this, and every saved rule is checked against it, so a
 * rule can never use a field, operator or value the eligibility engine doesn't understand.
 */
public final class RuleCatalog {

    public enum Kind { NUMBER, CHOICE, YES_NO }

    /**
     * @param min, max  allowed range for numbers (null for other kinds)
     * @param choices   allowed values for choices (null for other kinds)
     */
    public record FieldSpec(RuleField field, String label, Kind kind, List<RuleOperator> operators,
                            BigDecimal min, BigDecimal max, List<String> choices) {
    }

    private static final List<RuleOperator> NUMBER_OPS = List.of(RuleOperator.GTE, RuleOperator.LTE);
    private static final List<RuleOperator> CHOICE_OPS = List.of(RuleOperator.IN, RuleOperator.NOT_IN, RuleOperator.EQ);
    private static final List<RuleOperator> YES_NO_OPS = List.of(RuleOperator.BOOL);

    public static final List<FieldSpec> FIELDS = List.of(
            choice(RuleField.EDUCATION_LEVEL, "Course level", names(EducationLevel.values())),
            new FieldSpec(RuleField.YEAR_OF_STUDY, "Year of study", Kind.NUMBER, NUMBER_OPS,
                    BigDecimal.ONE, BigDecimal.valueOf(6), null),
            number(RuleField.CGPA, "CGPA (out of 10)", 0, 10),
            number(RuleField.CLASS10_PERCENTAGE, "Class 10 percentage", 0, 100),
            number(RuleField.CLASS12_PERCENTAGE, "Class 12 percentage", 0, 100),
            choice(RuleField.CATEGORY, "Category", names(SocialCategory.values())),
            choice(RuleField.GENDER, "Gender", names(Gender.values())),
            choice(RuleField.DOMICILE_STATE, "Domicile state", IndianStates.ALL),
            yesNo(RuleField.HAS_DISABILITY, "Has a disability"),
            yesNo(RuleField.MINORITY, "Belongs to a minority community"),
            yesNo(RuleField.IS_BPL, "Has a BPL card"),
            number(RuleField.ANNUAL_FAMILY_INCOME, "Annual family income (₹)", 0, 100_000_000));

    private static final Map<RuleField, FieldSpec> BY_FIELD = FIELDS.stream()
            .collect(java.util.stream.Collectors.toMap(FieldSpec::field, f -> f));

    private RuleCatalog() {
    }

    public static FieldSpec spec(RuleField field) {
        return BY_FIELD.get(field);
    }

    /**
     * Checks one rule's operator and values. Returns an error message, or null if the rule is
     * fine. Values are expected trimmed.
     */
    public static String check(RuleField field, RuleOperator operator, List<String> values) {
        FieldSpec spec = spec(field);
        if (!spec.operators().contains(operator)) {
            return spec.label() + " can't be compared with \"" + operator.name() + "\".";
        }
        if (values == null || values.isEmpty() || values.stream().anyMatch(String::isBlank)) {
            return "Give a value.";
        }
        boolean single = operator != RuleOperator.IN && operator != RuleOperator.NOT_IN;
        if (single && values.size() != 1) {
            return "Give exactly one value.";
        }
        if (Set.copyOf(values).size() != values.size()) {
            return "A value is listed twice.";
        }
        return switch (spec.kind()) {
            case NUMBER -> checkNumber(spec, values.get(0));
            case YES_NO -> values.get(0).equals("true") || values.get(0).equals("false")
                    ? null : "Choose yes or no.";
            case CHOICE -> values.stream().filter(v -> !spec.choices().contains(v)).findFirst()
                    .map(v -> "\"" + v + "\" isn't one of the allowed values.").orElse(null);
        };
    }

    private static String checkNumber(FieldSpec spec, String value) {
        BigDecimal number;
        try {
            number = new BigDecimal(value);
        } catch (NumberFormatException e) {
            return "Enter a number.";
        }
        if (number.compareTo(spec.min()) < 0 || number.compareTo(spec.max()) > 0) {
            return "Enter a number from " + spec.min().toPlainString() + " to " + spec.max().toPlainString() + ".";
        }
        if (spec.field() == RuleField.YEAR_OF_STUDY && number.stripTrailingZeros().scale() > 0) {
            return "Enter a whole number.";
        }
        return null;
    }

    private static FieldSpec number(RuleField field, String label, long min, long max) {
        return new FieldSpec(field, label, Kind.NUMBER, NUMBER_OPS, BigDecimal.valueOf(min), BigDecimal.valueOf(max), null);
    }

    private static FieldSpec choice(RuleField field, String label, List<String> choices) {
        return new FieldSpec(field, label, Kind.CHOICE, CHOICE_OPS, null, null, choices);
    }

    private static FieldSpec yesNo(RuleField field, String label) {
        return new FieldSpec(field, label, Kind.YES_NO, YES_NO_OPS, null, null, null);
    }

    private static List<String> names(Enum<?>[] values) {
        return Arrays.stream(values).map(Enum::name).toList();
    }
}
