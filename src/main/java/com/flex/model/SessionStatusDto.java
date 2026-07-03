package com.flex.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Read-only snapshot of session state sent over WebSocket and the status REST endpoint.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SessionStatusDto {

    private boolean sessionActive;
    private boolean confirmed;
    private String pin;
    private int secondsRemaining;
    private int windowSeconds;      // total configured window (for countdown display)
    private String sessionId;
    private List<Student> students;
}