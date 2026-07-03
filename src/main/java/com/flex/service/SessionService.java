package com.flex.service;

import com.flex.model.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Orchestrates the full lifecycle of an attendance session:
 * start → submit → drop → confirm → edit → (export handled separately).
 *
 * <p>All state is held in memory via {@link SessionState}.
 * Thread safety: methods are synchronized on the session object where necessary,
 * since concurrent student submissions may arrive simultaneously.
 *
 * <p>WebSocket broadcasts are sent after every state change so all connected
 * clients (teacher dashboard + student phones) stay in sync without polling.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SessionService {

    private static final String WS_TOPIC = "/topic/session";

    private final RosterLoader           rosterLoader;
    private final SimpMessagingTemplate  messagingTemplate;
    private final AttendanceFileService  attendanceFileService;

    /** The single live session; null when no session has been started yet. */
    private volatile SessionState currentSession;

    /** The date currently selected by the teacher for attendance marking. */
    private volatile LocalDate selectedDate = LocalDate.now();

    // ── PIN management ────────────────────────────────────────────────────────

    /** Returns the saved PIN from disk, or null if none saved. */
    public String getSavedPin() {
        return attendanceFileService.loadPin();
    }

    /** Generates a random easy-to-type PIN (4 digits, no weird chars). */
    public String generateEasyPin() {
        SecureRandom r = new SecureRandom();
        // Generate a 4-digit number that's easy to say and type
        int pin = 1000 + r.nextInt(9000); // 1000–9999, avoids leading-zero confusion
        return String.valueOf(pin);
    }

    // ── Date selection ────────────────────────────────────────────────────────

    public LocalDate getSelectedDate() { return selectedDate; }

    public void setSelectedDate(LocalDate date) {
        this.selectedDate = date;
        log.info("Teacher selected date: {}", date);
    }

    /** Returns all dates with saved attendance, plus whether each is editable. */
    public java.util.Set<String> getSavedDates() {
        return attendanceFileService.getSavedDates();
    }

    /** Returns the attendance records for the selected date (for historical editing). */
    public List<AttendanceRecord> getRecordsForSelectedDate() {
        return attendanceFileService.loadRecordsForDate(selectedDate);
    }

    // ── Session lifecycle ─────────────────────────────────────────────────────

    /**
     * Starts a new attendance session.
     * Rejects the request if a session is already active (window still open).
     * Saves the PIN to disk only if it's a new (changed) PIN.
     */
    public ApiResponse<SessionStatusDto> startSession(int windowSeconds, String pin) {
        if (currentSession != null && currentSession.isActive() && !currentSession.isWindowExpired()) {
            return ApiResponse.error("An attendance session is already active.");
        }
        if (windowSeconds < 10 || windowSeconds > 300) {
            return ApiResponse.error("Window duration must be between 10 and 300 seconds.");
        }

        // Use supplied pin or generate one
        String usePin = (pin != null && !pin.isBlank()) ? pin.trim() : generateEasyPin();

        // Save PIN to file only if it differs from the currently saved one
        String savedPin = attendanceFileService.loadPin();
        if (!usePin.equals(savedPin)) {
            attendanceFileService.savePin(usePin);
            log.info("New PIN saved: {}", usePin);
        }

        long windowMs     = windowSeconds * 1000L;
        List<Student> freshRoster;

        // If the selected date already has records, pre-fill from those
        List<AttendanceRecord> existing = attendanceFileService.loadRecordsForDate(selectedDate);
        if (!existing.isEmpty()) {
            freshRoster = rosterLoader.buildFreshRoster();
            // Pre-fill statuses from the saved file
            for (Student s : freshRoster) {
                existing.stream()
                        .filter(r -> r.getRollNumber().equalsIgnoreCase(s.getRollNumber()))
                        .findFirst()
                        .ifPresent(r -> {
                            try {
                                s.setStatus(AttendanceStatus.valueOf(r.getStatus()));
                            } catch (IllegalArgumentException ignore) {}
                        });
            }
        } else {
            freshRoster = rosterLoader.buildFreshRoster();
        }

        currentSession = SessionState.newSession(usePin, freshRoster, windowMs);
        currentSession.setDate(selectedDate);

        log.info("Session started. PIN={} sessionId={} date={}", usePin, currentSession.getSessionId(), selectedDate);

        scheduleWindowClose(currentSession.getSessionId());

        SessionStatusDto dto = buildStatusDto();
        broadcast(dto);
        return ApiResponse.ok("Session started.", dto);
    }

    /**
     * Processes a student submission.
     * Validates: session active, window open, PIN correct, roll number registered,
     * roll not already submitted, device not already used.
     */
    public synchronized ApiResponse<Void> submitAttendance(SubmissionRequest request, String clientIp) {
        if (currentSession == null || !currentSession.isActive()) {
            return ApiResponse.error("No active session. Please see your teacher.");
        }
        if (currentSession.isWindowExpired()) {
            currentSession.setActive(false);
            return ApiResponse.error("Session window has closed. Please see your teacher.");
        }
        if (!currentSession.getPin().equals(request.getPin())) {
            return ApiResponse.error("Incorrect PIN. Please try again.");
        }

        String roll = normalizeRollNumber(request.getRollNumber());
        if (roll == null) {
            return ApiResponse.error("Invalid roll number. Use format: 24L3007.");
        }

        Optional<Student> studentOpt = findStudent(roll);
        if (studentOpt.isEmpty()) {
            return ApiResponse.error("Roll number not found. Check and try again.");
        }
        if (currentSession.getSubmittedRolls().contains(roll)) {
            return ApiResponse.error("Attendance already submitted for this roll number.");
        }

        // IP-based duplicate check — catches proxy submissions from same device
        if (clientIp != null && !clientIp.isBlank()
                && currentSession.getUsedIps().contains(clientIp)) {
            return ApiResponse.error("Attendance already submitted from this device.");
        }

        // Client-side fingerprint as secondary check
        String fingerprint = request.getDeviceFingerprint();
        if (fingerprint != null && !fingerprint.isBlank()
                && currentSession.getUsedDevices().contains(fingerprint)) {
            return ApiResponse.error("Attendance already submitted from this device.");
        }

        Student student = studentOpt.get();
        long elapsed    = System.currentTimeMillis() - currentSession.getStartTime();
        boolean isLate  = currentSession.isLateSubmission();

        student.setStatus(AttendanceStatus.PENDING);
        student.setSubmittedAt(elapsed);
        student.setFlaggedLate(isLate);

        currentSession.getSubmittedRolls().add(roll);
        if (clientIp != null && !clientIp.isBlank()) {
            currentSession.getUsedIps().add(clientIp);
        }
        if (fingerprint != null && !fingerprint.isBlank()) {
            currentSession.getUsedDevices().add(fingerprint);
        }

        log.info("Submission: roll={} late={} ip={} elapsed={}ms", roll, isLate, clientIp, elapsed);

        broadcast(buildStatusDto());
        return ApiResponse.ok("Submitted — Waiting for teacher to confirm.");
    }

    /** Extends the active session window by 10 seconds. Unlimited uses. */
    public ApiResponse<Void> extendWindow() {
        if (currentSession == null || !currentSession.isActive()) {
            return ApiResponse.error("No active session to extend.");
        }
        currentSession.extendWindow();
        log.info("Session window extended by 10s. sessionId={}", currentSession.getSessionId());
        broadcast(buildStatusDto());
        return ApiResponse.ok("Window extended by 10 seconds.");
    }

    /** Teacher drops a flagged PENDING submission back to ABSENT. */
    public ApiResponse<Void> dropSubmission(String rollNumber) {
        if (currentSession == null) {
            return ApiResponse.error("No session in progress.");
        }

        String roll = normalizeRollNumber(rollNumber);
        if (roll == null) {
            return ApiResponse.error("Invalid roll number.");
        }
        Optional<Student> studentOpt = findStudent(roll);
        if (studentOpt.isEmpty()) {
            return ApiResponse.error("Roll number not found.");
        }

        Student student = studentOpt.get();
        if (student.getStatus() != AttendanceStatus.PENDING) {
            return ApiResponse.error("Student is not in PENDING state.");
        }

        student.setStatus(AttendanceStatus.ABSENT);
        student.setSubmittedAt(null);
        student.setFlaggedLate(false);
        currentSession.getSubmittedRolls().remove(roll);

        log.info("Submission dropped: roll={}", roll);

        broadcast(buildStatusDto());
        return ApiResponse.ok("Submission dropped.");
    }

    /**
     * Teacher confirms attendance: PENDING → PRESENT, everything else → ABSENT.
     * Saves confirmed attendance to the file.
     */
    public ApiResponse<Void> confirmAttendance() {
        if (currentSession == null) {
            return ApiResponse.error("No session in progress.");
        }
        if (currentSession.isActive() && !currentSession.isWindowExpired()) {
            return ApiResponse.error("Attendance window is still open. Wait for it to close.");
        }
        boolean wasConfirmed = currentSession.isConfirmed();
        // Allow re-confirm to persist manual edits without error.
        if (!wasConfirmed) {
            currentSession.setActive(false);
            currentSession.setConfirmed(true);

            currentSession.getStudents().forEach(s -> {
                if (s.getStatus() == AttendanceStatus.PENDING) {
                    s.setStatus(AttendanceStatus.PRESENT);
                } else if (s.getStatus() != AttendanceStatus.PRESENT
                        && s.getStatus() != AttendanceStatus.LATE
                        && s.getStatus() != AttendanceStatus.ABSENT) {
                    s.setStatus(AttendanceStatus.ABSENT);
                }
            });
        }

        // Persist to file (also covers re-confirm after manual edits)
        LocalDate date = currentSession.getDate() != null ? currentSession.getDate() : LocalDate.now();
        attendanceFileService.saveAttendanceForDate(date, currentSession.getStudents());

        log.info("Attendance confirmed. sessionId={} date={}", currentSession.getSessionId(), date);

        broadcast(buildStatusDto());
        return ApiResponse.ok(wasConfirmed
                ? "Attendance re-confirmed."
                : "Attendance confirmed.");
    }

    /**
     * Teacher manually sets a student's status (PRESENT / ABSENT / LATE).
     * Works both for the live session and for historical date editing.
     */
    public ApiResponse<Void> editAttendance(EditRequest request) {
        String roll      = normalizeRollNumber(request.getRollNumber());
        AttendanceStatus newStatus = request.getStatus();
        if (roll == null) {
            return ApiResponse.error("Invalid roll number. Use format: 24L3007.");
        }

        // Historical edit (no live session required)
        if (request.getDate() != null && !request.getDate().isBlank()) {
            LocalDate date;
            try {
                date = LocalDate.parse(request.getDate());
            } catch (Exception e) {
                return ApiResponse.error("Invalid date format. Use yyyy-MM-dd.");
            }
            boolean ok = attendanceFileService.updateStudentStatus(date, roll, newStatus.name());
            if (!ok) return ApiResponse.error("Record not found for that date/roll.");
            broadcast(buildStatusDto());
            return ApiResponse.ok("Attendance updated for " + date + ".");
        }

        // Live session edit
        if (currentSession == null || !currentSession.isConfirmed()) {
            return ApiResponse.error("Manual edits are only allowed after confirming attendance.");
        }

        Optional<Student> studentOpt = findStudent(roll);
        if (studentOpt.isEmpty()) {
            return ApiResponse.error("Roll number not found.");
        }

        Student student = studentOpt.get();
        student.setStatus(newStatus);
        student.setManuallyEdited(true);

        // Persist updated status
        LocalDate date = currentSession.getDate() != null ? currentSession.getDate() : LocalDate.now();
        attendanceFileService.saveAttendanceForDate(date, currentSession.getStudents());

        log.info("Manual edit: roll={} newStatus={}", roll, newStatus);

        broadcast(buildStatusDto());
        return ApiResponse.ok("Attendance updated.");
    }

    /** Builds the full class roster as AttendanceRecord list (all ABSENT) — used for manual edit mode on fresh dates. */
    public List<AttendanceRecord> buildRosterAsRecords() {
        return rosterLoader.buildFreshRoster().stream().map(s -> {
            AttendanceRecord r = new AttendanceRecord();
            r.setSerialNumber(s.getSerialNumber());
            r.setRollNumber(s.getRollNumber());
            r.setName(s.getName());
            r.setStatus("ABSENT");
            return r;
        }).collect(java.util.stream.Collectors.toList());
    }

    public ApiResponse<Void> forceEndSession() {
        if (currentSession == null || !currentSession.isActive()) {
            return ApiResponse.error("No active session.");
        }
        currentSession.setActive(false);
        broadcast(buildStatusDto());
        return ApiResponse.ok(null);
    }

    // ── Read access ───────────────────────────────────────────────────────────

    public SessionStatusDto getStatus() { return buildStatusDto(); }
    public SessionState getCurrentSession() { return currentSession; }

    // ── Internal helpers ──────────────────────────────────────────────────────

    private Optional<Student> findStudent(String rollNumber) {
        if (currentSession == null) return Optional.empty();
        String target = normalizeRollNumber(rollNumber);
        if (target == null) return Optional.empty();
        return currentSession.getStudents().stream()
                .filter(s -> target.equals(normalizeRollNumber(s.getRollNumber())))
                .findFirst();
    }

    private String normalizeRollNumber(String raw) {
        if (raw == null) return null;
        String compact = raw.trim().toUpperCase().replaceAll("[^A-Z0-9]", "");
        if (!compact.matches("^\\d{2}[A-Z]\\d{4}$")) return null;
        return compact;
    }

    private SessionStatusDto buildStatusDto() {
        if (currentSession == null) {
            return new SessionStatusDto(false, false, null, 0, 0, null, List.of());
        }
        if (currentSession.isActive() && currentSession.isWindowExpired()) {
            currentSession.setActive(false);
        }
        return new SessionStatusDto(
                currentSession.isActive(),
                currentSession.isConfirmed(),
                currentSession.isActive() ? currentSession.getPin() : null,
                currentSession.secondsRemaining(),
                currentSession.windowSeconds(),
                currentSession.getSessionId(),
                currentSession.getStudents()
        );
    }

    private void broadcast(SessionStatusDto dto) {
        messagingTemplate.convertAndSend(WS_TOPIC, dto);
    }

    private void scheduleWindowClose(String sessionId) {
        Thread thread = new Thread(() -> {
            try {
                // Poll every 500ms so window extensions are respected immediately
                while (true) {
                    Thread.sleep(500);
                    if (currentSession == null || !sessionId.equals(currentSession.getSessionId())) return;
                    if (!currentSession.isActive()) return;
                    if (currentSession.isWindowExpired()) {
                        currentSession.setActive(false);
                        log.info("Attendance window closed automatically. sessionId={}", sessionId);
                        broadcast(buildStatusDto());
                        return;
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        thread.setDaemon(true);
        thread.start();
    }
}