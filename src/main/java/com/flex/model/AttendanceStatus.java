package com.flex.model;

/**
 * Possible attendance states for a student in a session.
 * Using an enum prevents magic string comparisons across the codebase.
 */
public enum AttendanceStatus {
    ABSENT,
    PENDING,
    PRESENT,
    LATE
}
