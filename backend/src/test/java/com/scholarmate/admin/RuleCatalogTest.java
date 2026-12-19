package com.scholarmate.admin;

import com.scholarmate.entity.RuleField;
import com.scholarmate.entity.RuleOperator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RuleCatalogTest {

    @Test
    void everyFieldIsDescribed() {
        assertThat(RuleCatalog.FIELDS).extracting(RuleCatalog.FieldSpec::field)
                .containsExactlyInAnyOrder(RuleField.values());
    }

    @Test
    void acceptsSensibleRules() {
        assertThat(RuleCatalog.check(RuleField.ANNUAL_FAMILY_INCOME, RuleOperator.LTE, List.of("250000"))).isNull();
        assertThat(RuleCatalog.check(RuleField.CATEGORY, RuleOperator.IN, List.of("SC", "ST"))).isNull();
        assertThat(RuleCatalog.check(RuleField.DOMICILE_STATE, RuleOperator.IN, List.of("Kerala"))).isNull();
        assertThat(RuleCatalog.check(RuleField.HAS_DISABILITY, RuleOperator.BOOL, List.of("true"))).isNull();
        assertThat(RuleCatalog.check(RuleField.YEAR_OF_STUDY, RuleOperator.LTE, List.of("2"))).isNull();
    }

    @Test
    void refusesRulesTheEngineCantUse() {
        assertThat(RuleCatalog.check(RuleField.CGPA, RuleOperator.IN, List.of("8"))).contains("can't be compared");
        assertThat(RuleCatalog.check(RuleField.CLASS12_PERCENTAGE, RuleOperator.GTE, List.of("120"))).contains("0 to 100");
        assertThat(RuleCatalog.check(RuleField.CGPA, RuleOperator.GTE, List.of("eight"))).isEqualTo("Enter a number.");
        assertThat(RuleCatalog.check(RuleField.CATEGORY, RuleOperator.IN, List.of("SC", "XYZ"))).contains("\"XYZ\"");
        assertThat(RuleCatalog.check(RuleField.DOMICILE_STATE, RuleOperator.IN, List.of("kerala"))).contains("allowed");
        assertThat(RuleCatalog.check(RuleField.MINORITY, RuleOperator.BOOL, List.of("maybe"))).contains("yes or no");
        assertThat(RuleCatalog.check(RuleField.CGPA, RuleOperator.GTE, List.of("6", "7"))).contains("exactly one");
        assertThat(RuleCatalog.check(RuleField.CATEGORY, RuleOperator.IN, List.of())).isEqualTo("Give a value.");
        assertThat(RuleCatalog.check(RuleField.CATEGORY, RuleOperator.IN, List.of("SC", "SC"))).contains("twice");
        assertThat(RuleCatalog.check(RuleField.YEAR_OF_STUDY, RuleOperator.LTE, List.of("2.5"))).contains("whole");
    }
}
