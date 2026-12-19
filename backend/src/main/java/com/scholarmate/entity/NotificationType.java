package com.scholarmate.entity;

public enum NotificationType {
    /** A tracked application's last date is close. */
    DEADLINE,
    /** Scholarships newly match the student's profile. */
    NEW_MATCH,
    /** An awarded scholarship is due for renewal. */
    RENEWAL,
    /** Someone else changed an application's status. */
    STATUS
}
