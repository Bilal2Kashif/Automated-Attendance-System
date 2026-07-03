package com.flex.model;

import lombok.Data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Holds the complete in-memory state of one attendance session.
 */
@Data
public class SessionState {

    public static final long DEFAULT_WINDOW_MS = 30_000L;

    private String sessionId;
    private String pin;

    private boolean active;
    private boolean confirmed;

    private long startTime;
    private long windowDurationMs;

    /** The date this session is recording attendance for. */
    private LocalDate date;

    private List<Student> students    = new ArrayList<>();
    private Set<String>   usedDevices  = new HashSet<>();
    private Set<String>   submittedRolls = new HashSet<>();
    private Set<String>   usedIps      = new HashSet<>();

    public static SessionState newSession(String pin, List<Student> students, long windowDurationMs) {
        SessionState s = new SessionState();
        s.sessionId        = UUID.randomUUID().toString();
        s.pin              = pin;
        s.active           = true;
        s.confirmed        = false;
        s.startTime        = System.currentTimeMillis();
        s.windowDurationMs = windowDurationMs;
        s.students         = students;
        s.date             = LocalDate.now();
        return s;
    }

    public long millisecondsRemaining() {
        long elapsed = System.currentTimeMillis() - startTime;
        return Math.max(0, windowDurationMs - elapsed);
    }

    public int secondsRemaining() {
        return (int) Math.ceil(millisecondsRemaining() / 1000.0);
    }

    public boolean isWindowExpired() {
        return System.currentTimeMillis() - startTime >= windowDurationMs;
    }

    public boolean isLateSubmission() {
        long remaining = windowDurationMs - (System.currentTimeMillis() - startTime);
        return remaining <= 10_000L; // flagged if submitted in the last 10 seconds
    }

    public int windowSeconds() {
        return (int) (windowDurationMs / 1000);
    }

    /** Extends the window by 10 seconds. Unlimited uses — teacher's call. */
    public boolean extendWindow() {
        windowDurationMs += 10_000L;
        return true;
    }
}