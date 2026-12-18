package com.scholarmate.eligibility;

import com.scholarmate.entity.RuleField;

/**
 * One rule checked against a profile.
 *
 * @param yourValue the student's value as text, or null when the profile doesn't have it
 * @param hint      why the rule isn't met, in plain words; null when it is met
 */
public record RuleCheck(String label, RuleField field, Outcome outcome, boolean mustMeet, int weight,
                        String yourValue, String hint) {

    public enum Outcome {
        MET,
        NOT_MET,
        /** The profile doesn't have the value this rule needs. */
        UNKNOWN
    }
}
