package com.flex.controller;

import com.flex.model.*;
import com.flex.service.AttendanceFileService;
import com.flex.service.ExcelExportService;
import com.flex.service.NetworkInfoService;
import com.flex.service.SessionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AttendanceController {

    private final SessionService         sessionService;
    private final ExcelExportService     excelExportService;
    private final NetworkInfoService     networkInfoService;
    private final AttendanceFileService  attendanceFileService;

    // ── PIN management ────────────────────────────────────────────────────────

    /** Returns the saved PIN from disk (so teacher portal can pre-fill it). */
    @GetMapping("/pin/saved")
    public ResponseEntity<ApiResponse<Map<String, String>>> getSavedPin() {
        String pin = sessionService.getSavedPin();
        if (pin == null) {
            pin = sessionService.generateEasyPin();
        }
        return ResponseEntity.ok(ApiResponse.ok("OK", Map.of("pin", pin)));
    }

    /** Generates a new random easy-to-type PIN without saving it yet. */
    @GetMapping("/pin/generate")
    public ResponseEntity<ApiResponse<Map<String, String>>> generatePin() {
        String pin = sessionService.generateEasyPin();
        return ResponseEntity.ok(ApiResponse.ok("OK", Map.of("pin", pin)));
    }

    // ── Session management ────────────────────────────────────────────────────

    @PostMapping("/session/start")
    public ResponseEntity<ApiResponse<SessionStatusDto>> startSession(
            @RequestParam(defaultValue = "30") int windowSeconds,
            @RequestParam(required = false) String pin) {
        ApiResponse<SessionStatusDto> response = sessionService.startSession(windowSeconds, pin);
        int status = response.isSuccess() ? 200 : 409;
        return ResponseEntity.status(status).body(response);
    }

    @GetMapping("/session/status")
    public ResponseEntity<ApiResponse<SessionStatusDto>> getStatus() {
        return ResponseEntity.ok(ApiResponse.ok("OK", sessionService.getStatus()));
    }

    @PostMapping("/session/submit")
    public ResponseEntity<ApiResponse<Void>> submitAttendance(
            @RequestBody SubmissionRequest request,
            jakarta.servlet.http.HttpServletRequest httpRequest) {
        if (request.getRollNumber() == null || request.getRollNumber().isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Roll number is required."));
        }
        if (request.getPin() == null || request.getPin().isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("PIN is required."));
        }
        // Prefer X-Forwarded-For (set by proxies) then fall back to direct remote addr
        String ip = httpRequest.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank()) ip = httpRequest.getRemoteAddr();
        ApiResponse<Void> response = sessionService.submitAttendance(request, ip);
        int status = response.isSuccess() ? 200 : 400;
        return ResponseEntity.status(status).body(response);
    }

    @PostMapping("/session/extend")
    public ResponseEntity<ApiResponse<Void>> extendWindow() {
        ApiResponse<Void> response = sessionService.extendWindow();
        return ResponseEntity.ok(response);
    }

    @PostMapping("/session/drop/{rollNumber}")
    public ResponseEntity<ApiResponse<Void>> dropSubmission(@PathVariable String rollNumber) {
        ApiResponse<Void> response = sessionService.dropSubmission(rollNumber);
        int status = response.isSuccess() ? 200 : 400;
        return ResponseEntity.status(status).body(response);
    }

    @PostMapping("/session/confirm")
    public ResponseEntity<ApiResponse<Void>> confirmAttendance() {
        ApiResponse<Void> response = sessionService.confirmAttendance();
        int status = response.isSuccess() ? 200 : 400;
        return ResponseEntity.status(status).body(response);
    }

    @PostMapping("/session/edit")
    public ResponseEntity<ApiResponse<Void>> editAttendance(@RequestBody EditRequest request) {
        if (request.getRollNumber() == null || request.getStatus() == null) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Roll number and status are required."));
        }
        ApiResponse<Void> response = sessionService.editAttendance(request);
        int status = response.isSuccess() ? 200 : 400;
        return ResponseEntity.status(status).body(response);
    }

    // ── Date selection ────────────────────────────────────────────────────────

    /** Returns the full roster for a date — saved statuses if the date has records, otherwise all ABSENT. */
    @GetMapping("/attendance/roster")
    public ResponseEntity<ApiResponse<List<AttendanceRecord>>> getRosterForDate(
            @RequestParam String date) {
        try {
            LocalDate d = LocalDate.parse(date);
            List<AttendanceRecord> saved = attendanceFileService.loadRecordsForDate(d);

            if (!saved.isEmpty()) {
                return ResponseEntity.ok(ApiResponse.ok("OK", saved));
            }

            // No saved records — return fresh roster with all ABSENT
            List<AttendanceRecord> fresh = sessionService.buildRosterAsRecords();
            return ResponseEntity.ok(ApiResponse.ok("OK", fresh));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Invalid date: " + date));
        }
    }

    /** Returns all dates that have saved attendance records. */
    @GetMapping("/attendance/dates")
    public ResponseEntity<ApiResponse<Set<String>>> getSavedDates() {
        return ResponseEntity.ok(ApiResponse.ok("OK", sessionService.getSavedDates()));
    }

    @GetMapping("/roster")
    public List<AttendanceRecord> getFullRoster() {
        return sessionService.buildRosterAsRecords();
    }

    /** Returns the attendance records for a specific date. */
    @GetMapping("/attendance/records")
    public ResponseEntity<ApiResponse<List<AttendanceRecord>>> getRecordsForDate(
            @RequestParam String date) {
        try {
            LocalDate d = LocalDate.parse(date);
            List<AttendanceRecord> records = attendanceFileService.loadRecordsForDate(d);
            return ResponseEntity.ok(ApiResponse.ok("OK", records));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Invalid date: " + date));
        }
    }

    /** Sets the teacher's selected date for the next session. */
    @PostMapping("/attendance/select-date")
    public ResponseEntity<ApiResponse<Void>> selectDate(@RequestParam String date) {
        try {
            sessionService.setSelectedDate(LocalDate.parse(date));
            return ResponseEntity.ok(ApiResponse.ok("Date selected: " + date));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Invalid date: " + date));
        }
    }

    /** Deletes all attendance records for a specific date. */
    @DeleteMapping("/attendance/delete")
    public ResponseEntity<ApiResponse<Void>> deleteAttendanceForDate(@RequestParam String date) {
        try {
            LocalDate d = LocalDate.parse(date);
            boolean deleted = attendanceFileService.deleteRecordsForDate(d);
            if (!deleted) return ResponseEntity.ok(ApiResponse.error("No records found for " + date));
            return ResponseEntity.ok(ApiResponse.ok("Attendance for " + date + " deleted."));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Invalid date: " + date));
        }
    }

    // ── Excel export ──────────────────────────────────────────────────────────

    @GetMapping("/session/export")
    public ResponseEntity<?> exportExcel(@RequestParam(required = false) String date) {
        try {
            byte[] excelBytes;
            String filename;

            if (date != null && !date.isBlank()) {
                // Export from saved file for a specific date
                LocalDate d = LocalDate.parse(date);
                List<AttendanceRecord> records = attendanceFileService.loadRecordsForDate(d);
                if (records.isEmpty()) {
                    return ResponseEntity.badRequest()
                            .body(ApiResponse.error("No attendance records found for " + date));
                }
                excelBytes = excelExportService.generateExcelFromRecords(records, d);
                filename   = excelExportService.buildFileName(d);
            } else {
                // Export from live session
                SessionState session = sessionService.getCurrentSession();
                if (session == null) {
                    return ResponseEntity.badRequest()
                            .body(ApiResponse.error("No session data available to export."));
                }
                if (!session.isConfirmed()) {
                    return ResponseEntity.badRequest()
                            .body(ApiResponse.error("Please confirm attendance before exporting."));
                }
                excelBytes = excelExportService.generateExcel(session);
                filename   = excelExportService.buildFileName(session.getDate() != null ? session.getDate() : LocalDate.now());
            }

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .contentLength(excelBytes.length)
                    .body(excelBytes);
        } catch (IOException e) {
            log.error("Excel export failed", e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("Export failed: " + e.getMessage()));
        }
    }

    /** Exports all saved dates into a single workbook, one column per date. */
    @GetMapping("/session/export-all")
    public ResponseEntity<?> exportAllDates() {
        try {
            java.util.Set<String> dateStrings = sessionService.getSavedDates();
            if (dateStrings.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("No saved attendance records found."));
            }

            java.util.Map<LocalDate, List<AttendanceRecord>> allRecords = new java.util.TreeMap<>();
            for (String ds : dateStrings) {
                LocalDate d = LocalDate.parse(ds);
                allRecords.put(d, attendanceFileService.loadRecordsForDate(d));
            }

            // Use the roster from any date as the canonical student list (ordered)
            List<AttendanceRecord> roster = sessionService.buildRosterAsRecords();

            byte[] excelBytes = excelExportService.generateExcelAllDates(allRecords, roster);
            String filename   = excelExportService.buildFileNameAll();

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .contentLength(excelBytes.length)
                    .body(excelBytes);
        } catch (IOException e) {
            log.error("Full export failed", e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("Export failed: " + e.getMessage()));
        }
    }

    // ── WiFi credential persistence ───────────────────────────────────────────

    @GetMapping("/wifi/saved")
    public ResponseEntity<ApiResponse<Map<String, String>>> getSavedWifi() {
        Map<String, String> wifi = attendanceFileService.loadWifi();
        return ResponseEntity.ok(ApiResponse.ok("OK", wifi));
    }

    @PostMapping("/wifi/save")
    public ResponseEntity<ApiResponse<Void>> saveWifi(
            @RequestParam(defaultValue = "") String ssid,
            @RequestParam(defaultValue = "") String password,
            @RequestParam(defaultValue = "WPA") String type) {
        attendanceFileService.saveWifi(ssid, password, type);
        return ResponseEntity.ok(ApiResponse.ok("WiFi credentials saved."));
    }

    // ── Network info ──────────────────────────────────────────────────────────

    @GetMapping("/info/ip")
    public ResponseEntity<Map<String, String>> getLocalIp() {
        String ip   = networkInfoService.getLocalIpAddress();
        String ssid = networkInfoService.getCurrentSsid();
        return ResponseEntity.ok(Map.of(
                "ip",         ip,
                "studentUrl", "http://" + ip + ":8080/student",
                "ssid",       ssid
        ));
    }
    @PostMapping("/session/end")
    public ResponseEntity<ApiResponse<Void>> endSession() {
        ApiResponse<Void> response = sessionService.forceEndSession();
        return ResponseEntity.ok(response);
    }
}