package com.scholarmate.entity;

/** Where a student's application stands. Students apply on the scholarship's official portal. */
public enum ApplicationStatus {
    /** Tracked, not applied yet. */
    PLANNED,
    APPLIED,
    /** The provider is verifying or shortlisting. */
    UNDER_REVIEW,
    AWARDED,
    NOT_SELECTED,
    /** The student stopped the application. */
    WITHDRAWN
}
