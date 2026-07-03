package com.flex.model;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object for a student's attendance submission.
 * Kept separate from the Student model — it represents an inbound request,
 * not a domain entity (Single Responsibility Principle).
 */
@Data
@NoArgsConstructor
public class SubmissionRequest {

    /** Student's roll number, e.g. "24L3007". */
    private String rollNumber;

    /** 4-digit PIN announced by the teacher. */
    private String pin;

    /**
     * Opaque device fingerprint generated on the client side.
     * Composed of user-agent + screen resolution + language + timezone, hashed.
     */
    private String deviceFingerprint;
}