package com.scholarmate.eligibility;

/** Where a student stands against one scholarship's rules. */
public enum MatchStatus {
    /** Meets every must-meet rule. */
    ELIGIBLE,
    /** Fails no rule, but the profile is missing a value some rule needs. */
    MAYBE,
    /** Fails at least one must-meet rule. */
    NOT_ELIGIBLE
}
