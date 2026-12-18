package com.scholarmate.dto;

public enum ScholarshipStatus {
    /** Applications are open now. */
    OPEN,
    /** Opens on a known future date. */
    UPCOMING,
    /** No deadline announced yet for this academic year. */
    NOT_ANNOUNCED,
    /** The deadline has passed. */
    CLOSED
}
