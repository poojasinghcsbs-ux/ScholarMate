package com.scholarmate.dto;

import com.scholarmate.entity.ProviderType;
import com.scholarmate.entity.RuleField;
import com.scholarmate.entity.RuleOperator;

import java.time.LocalDate;
import java.util.List;

/**
 * A scholarship as the admin form sends it. Checked field by field in AdminScholarshipService,
 * so the form gets every problem at once, keyed like "title" or "rules[2].values".
 */
public record AdminScholarshipRequest(String slug, String title, String provider, ProviderType providerType,
                                      String description, String amountText, Long amountValue, LocalDate opensOn,
                                      LocalDate deadline, String applyUrl, String sourceUrl, String onlyFor,
                                      Boolean renewable, String renewalNotes, List<String> requiredDocuments,
                                      List<Rule> rules) {

    public record Rule(RuleField field, RuleOperator operator, List<String> values, String label, Boolean mustMeet,
                       Integer weight) {
    }
}
