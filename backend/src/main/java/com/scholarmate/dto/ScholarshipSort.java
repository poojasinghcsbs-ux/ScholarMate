package com.scholarmate.dto;

public enum ScholarshipSort {
    /** Open ones closing soonest first, then upcoming, not announced, and closed. */
    DEADLINE,
    /** Largest yearly amount first; amounts that depend on fees come last. */
    AMOUNT,
    TITLE,
    /** Signed-in students only: eligible first, then the closest matches. */
    MATCH
}
