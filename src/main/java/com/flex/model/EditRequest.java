package com.flex.model;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object for a teacher's manual attendance edit.
 * Supports PRESENT, ABSENT, and LATE statuses.
 */
@Data
@NoArgsConstructor
public class EditRequest {

    /** Roll number of the student whose status is being changed. */
    private String rollNumber;

    /** New status — PRESENT, ABSENT, or LATE. */
    private AttendanceStatus status;

    /** Optional: the date string (yyyy-MM-dd) for editing historical records. Null = current session. */
    private String date;
}
