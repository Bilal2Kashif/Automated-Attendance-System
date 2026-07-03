package com.flex.model;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * A single student's attendance entry for one date — used for file persistence.
 */
@Data
@NoArgsConstructor
public class AttendanceRecord {
    private int    serialNumber;
    private String rollNumber;
    private String name;
    /** "PRESENT", "ABSENT", or "LATE" */
    private String status;
}
