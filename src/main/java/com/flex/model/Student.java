package com.flex.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents a single student and their live attendance state for the current session.
 * Attendance status transitions: ABSENT → PENDING → PRESENT (or back via manual edit).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Student {

    private int serialNumber;
    private String rollNumber;
    private String name;

    // Existing absence record pre-filled into the Excel export
    private double existingAbsences;
    private double existingLate;

    // Live session state
    private AttendanceStatus status = AttendanceStatus.ABSENT;

    /** Milliseconds elapsed since the attendance window opened when this student submitted. */
    private Long submittedAt;

    /** True if submitted in the last 8 seconds of the 30-second window. */
    private boolean flaggedLate;

    /** True if teacher manually toggled this entry after confirmation. */
    private boolean manuallyEdited;
}