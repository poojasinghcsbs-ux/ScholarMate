package com.scholarmate.repository;

/** How many students track a scholarship. */
public interface ScholarshipCounts {
    Long getScholarshipId();

    long getTracked();
}
