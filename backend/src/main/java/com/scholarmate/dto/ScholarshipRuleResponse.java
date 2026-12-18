package com.scholarmate.dto;

import com.scholarmate.entity.ScholarshipRule;

import java.util.List;

public record ScholarshipRuleResponse(String field, String operator, List<String> values, String label,
                                      boolean mustMeet) {

    public static ScholarshipRuleResponse from(ScholarshipRule rule) {
        return new ScholarshipRuleResponse(rule.getField().name(), rule.getOperator().name(), rule.getValues(),
                rule.getLabel(), rule.isMustMeet());
    }
}
