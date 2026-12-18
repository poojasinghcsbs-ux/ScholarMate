package com.scholarmate.eligibility;

import com.scholarmate.eligibility.RuleCheck.Outcome;
import com.scholarmate.entity.EducationLevel;
import com.scholarmate.entity.Gender;
import com.scholarmate.entity.RuleField;
import com.scholarmate.entity.RuleOperator;
import com.scholarmate.entity.Scholarship;
import com.scholarmate.entity.ScholarshipRule;
import com.scholarmate.entity.SocialCategory;
import com.scholarmate.entity.StudentProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EligibilityEngineTest {

    private final EligibilityEngine engine = new EligibilityEngine();

    /** An SC girl from Madhya Pradesh in her first undergraduate year. */
    private static StudentProfile priya() {
        StudentProfile p = new StudentProfile(null);
        p.setGender(Gender.FEMALE);
        p.setCategory(SocialCategory.SC);
        p.setDomicileState("Madhya Pradesh");
        p.setHasDisability(false);
        p.setMinority(false);
        p.setBpl(false);
        p.setEducationLevel(EducationLevel.UNDERGRADUATE);
        p.setYearOfStudy(1);
        p.setClass12Percentage(new BigDecimal("82.40"));
        p.setAnnualFamilyIncome(240_000L);
        return p;
    }

    private static ScholarshipRule rule(RuleField field, RuleOperator op, String label, String... values) {
        return new ScholarshipRule(field, op, List.of(values), label);
    }

    private static Scholarship scholarship(ScholarshipRule... rules) {
        Scholarship s = new Scholarship();
        s.setRules(List.of(rules));
        return s;
    }

    @Test
    @DisplayName("Meets every rule: eligible with a full score")
    void eligible() {
        MatchResult r = engine.evaluate(priya(), scholarship(
                rule(RuleField.EDUCATION_LEVEL, RuleOperator.IN, "Studying: Undergraduate", "UNDERGRADUATE", "POSTGRADUATE"),
                rule(RuleField.CATEGORY, RuleOperator.IN, "SC or ST", "SC", "ST"),
                rule(RuleField.ANNUAL_FAMILY_INCOME, RuleOperator.LTE, "Income up to ₹2,50,000", "250000"),
                rule(RuleField.CLASS12_PERCENTAGE, RuleOperator.GTE, "60% in Class 12", "60"),
                rule(RuleField.GENDER, RuleOperator.EQ, "Girl students", "FEMALE"),
                rule(RuleField.HAS_DISABILITY, RuleOperator.BOOL, "Not for students with disabilities", "false")));
        assertEquals(MatchStatus.ELIGIBLE, r.status());
        assertEquals(100, r.score());
        assertEquals(6, r.met());
        r.checks().forEach(c -> assertNull(c.hint()));
    }

    @Test
    @DisplayName("Fails a rule: not eligible, with the student's own value in the reason")
    void notEligibleWithReason() {
        StudentProfile p = priya();
        p.setAnnualFamilyIncome(600_000L);
        MatchResult r = engine.evaluate(p, scholarship(
                rule(RuleField.EDUCATION_LEVEL, RuleOperator.IN, "Studying: Undergraduate", "UNDERGRADUATE"),
                rule(RuleField.ANNUAL_FAMILY_INCOME, RuleOperator.LTE, "Income up to ₹4,50,000", "450000")));
        assertEquals(MatchStatus.NOT_ELIGIBLE, r.status());
        assertEquals(50, r.score());
        assertEquals(1, r.failedMustMeet());
        RuleCheck income = r.checks().get(1);
        assertEquals(Outcome.NOT_MET, income.outcome());
        assertEquals("₹6,00,000", income.yourValue());
        assertEquals("Must be ₹4,50,000 or less; your family income is ₹6,00,000.", income.hint());
    }

    @Test
    @DisplayName("Explains list, minimum and yes/no rules in plain words")
    void hints() {
        StudentProfile p = priya();
        p.setClass12Percentage(new BigDecimal("55.50"));
        MatchResult r = engine.evaluate(p, scholarship(
                rule(RuleField.DOMICILE_STATE, RuleOperator.IN, "Domicile of Kerala", "Kerala"),
                rule(RuleField.CLASS12_PERCENTAGE, RuleOperator.GTE, "60% in Class 12", "60"),
                rule(RuleField.HAS_DISABILITY, RuleOperator.BOOL, "Students with disabilities", "true"),
                rule(RuleField.EDUCATION_LEVEL, RuleOperator.IN, "Studying: PhD", "DOCTORATE")));
        assertEquals(List.of(
                        "Your domicile state is Madhya Pradesh.",
                        "Needs 60% or more; your Class 12 percentage is 55.5%.",
                        "Your profile says no.",
                        "Your course level is Undergraduate."),
                r.checks().stream().map(RuleCheck::hint).toList());
    }

    @Test
    @DisplayName("Missing profile values: maybe, and says what to add")
    void maybeWhenIncomplete() {
        StudentProfile p = priya();
        p.setAnnualFamilyIncome(null);
        p.setDomicileState("  ");
        MatchResult r = engine.evaluate(p, scholarship(
                rule(RuleField.CATEGORY, RuleOperator.IN, "SC", "SC"),
                rule(RuleField.ANNUAL_FAMILY_INCOME, RuleOperator.LTE, "Income up to ₹2,50,000", "250000"),
                rule(RuleField.DOMICILE_STATE, RuleOperator.IN, "Domicile of MP", "Madhya Pradesh")));
        assertEquals(MatchStatus.MAYBE, r.status());
        assertEquals(33, r.score());
        assertEquals(Outcome.UNKNOWN, r.checks().get(1).outcome());
        assertEquals("Add your family income to your profile.", r.checks().get(1).hint());
        assertEquals("Add your domicile state to your profile.", r.checks().get(2).hint());
    }

    @Test
    @DisplayName("A failed rule outweighs missing values")
    void failureBeatsMissing() {
        StudentProfile p = priya();
        p.setAnnualFamilyIncome(null);
        MatchResult r = engine.evaluate(p, scholarship(
                rule(RuleField.GENDER, RuleOperator.EQ, "Boys", "MALE"),
                rule(RuleField.ANNUAL_FAMILY_INCOME, RuleOperator.LTE, "Income", "250000")));
        assertEquals(MatchStatus.NOT_ELIGIBLE, r.status());
    }

    @Test
    @DisplayName("A scholarship with no rules suits everyone")
    void noRules() {
        MatchResult r = engine.evaluate(priya(), scholarship());
        assertEquals(MatchStatus.ELIGIBLE, r.status());
        assertEquals(100, r.score());
    }

    @Test
    @DisplayName("An empty profile can't be ruled out yet")
    void emptyProfile() {
        MatchResult r = engine.evaluate(new StudentProfile(null), scholarship(
                rule(RuleField.CATEGORY, RuleOperator.IN, "SC", "SC")));
        assertEquals(MatchStatus.MAYBE, r.status());
        assertEquals(0, r.score());
    }

    @Test
    @DisplayName("Text values match whatever their case")
    void caseInsensitive() {
        StudentProfile p = priya();
        p.setDomicileState("madhya pradesh");
        MatchResult r = engine.evaluate(p, scholarship(
                rule(RuleField.DOMICILE_STATE, RuleOperator.IN, "MP", "Madhya Pradesh"),
                rule(RuleField.CATEGORY, RuleOperator.NOT_IN, "Not General", "GENERAL")));
        assertEquals(MatchStatus.ELIGIBLE, r.status());
    }

    @Test
    @DisplayName("The \"only for\" condition is passed on for the student to confirm")
    void onlyFor() {
        Scholarship s = scholarship(rule(RuleField.CATEGORY, RuleOperator.IN, "SC", "SC"));
        s.setOnlyFor("wards of beedi workers");
        MatchResult r = engine.evaluate(priya(), s);
        assertEquals(MatchStatus.ELIGIBLE, r.status());
        assertEquals("wards of beedi workers", r.toConfirm());
    }

    @Test
    @DisplayName("Rupees use Indian digit grouping")
    void indianGrouping() {
        assertEquals("999", EligibilityEngine.indianGrouping("999"));
        assertEquals("4,50,000", EligibilityEngine.indianGrouping("450000"));
        assertEquals("12,34,56,789", EligibilityEngine.indianGrouping("123456789"));
    }
}
