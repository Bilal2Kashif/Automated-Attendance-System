package com.flex.service;

import com.flex.model.AttendanceRecord;
import com.flex.model.Student;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Manages persistence of:
 *  1. The teacher's saved PIN (flex-pin.txt)
 *  2. Historical attendance records by date (flex-attendance.json)
 */
@Slf4j
@Service
public class AttendanceFileService {

    private static final String PIN_FILE        = "flex-pin.txt";
    private static final String ATTENDANCE_FILE = "flex-attendance.json";
    private static final DateTimeFormatter DATE_KEY = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final ObjectMapper mapper;

    public AttendanceFileService() {
        this.mapper = new ObjectMapper();
        this.mapper.enable(SerializationFeature.INDENT_OUTPUT);
    }

    // ── PIN persistence ───────────────────────────────────────────────────────

    /** Reads the saved PIN from disk, or returns null if not yet saved. */
    public String loadPin() {
        Path path = Paths.get(PIN_FILE);
        if (!Files.exists(path)) return null;
        try {
            String pin = Files.readString(path).trim();
            return pin.isEmpty() ? null : pin;
        } catch (IOException e) {
            log.warn("Could not read PIN file: {}", e.getMessage());
            return null;
        }
    }

    /** Saves the PIN to disk (only called when teacher actually starts with a new PIN). */
    public void savePin(String pin) {
        try {
            Files.writeString(Paths.get(PIN_FILE), pin);
            log.info("PIN saved to {}", PIN_FILE);
        } catch (IOException e) {
            log.error("Could not save PIN: {}", e.getMessage());
        }
    }

    // ── WiFi persistence ──────────────────────────────────────────────────────

    private static final String WIFI_FILE = "flex-wifi.json";

    /** Loads saved Wi-Fi credentials. Returns map with keys: ssid, password, type. */
    public Map<String, String> loadWifi() {
        Path path = Paths.get(WIFI_FILE);
        if (!Files.exists(path)) return Map.of();
        try {
            TypeReference<Map<String, String>> type = new TypeReference<Map<String, String>>() {};
            return mapper.readValue(path.toFile(), type);
        } catch (IOException e) {
            log.warn("Could not read WiFi file: {}", e.getMessage());
            return Map.of();
        }
    }

    /** Saves Wi-Fi credentials to disk. */
    public void saveWifi(String ssid, String password, String type) {
        Map<String, String> data = new java.util.LinkedHashMap<>();
        data.put("ssid",     ssid     != null ? ssid     : "");
        data.put("password", password != null ? password : "");
        data.put("type",     type     != null ? type     : "WPA");
        try {
            mapper.writeValue(Paths.get(WIFI_FILE).toFile(), data);
            log.info("WiFi credentials saved.");
        } catch (IOException e) {
            log.error("Could not save WiFi credentials: {}", e.getMessage());
        }
    }

    // ── Attendance record persistence ─────────────────────────────────────────

    /** Returns all attendance records keyed by date string (yyyy-MM-dd). */
    public Map<String, List<AttendanceRecord>> loadAllRecords() {
        Path path = Paths.get(ATTENDANCE_FILE);
        if (!Files.exists(path)) return new LinkedHashMap<>();
        try {
            TypeReference<Map<String, List<AttendanceRecord>>> type = new TypeReference<Map<String, List<AttendanceRecord>>>() {};
            return mapper.readValue(path.toFile(), type);
        } catch (IOException e) {
            log.error("Could not read attendance file: {}", e.getMessage());
            return new LinkedHashMap<>();
        }
    }

    /** Returns the record for a specific date, or empty list if none. */
    public List<AttendanceRecord> loadRecordsForDate(LocalDate date) {
        Map<String, List<AttendanceRecord>> all = loadAllRecords();
        return all.getOrDefault(date.format(DATE_KEY), List.of());
    }

    /** Returns all dates that have saved attendance records. */
    public Set<String> getSavedDates() {
        return loadAllRecords().keySet();
    }

    /**
     * Saves (or overwrites) attendance for a given date.
     * Uses the confirmed session students list.
     */
    public void saveAttendanceForDate(LocalDate date, List<Student> students) {
        Map<String, List<AttendanceRecord>> all = loadAllRecords();

        List<AttendanceRecord> records = new ArrayList<>();
        for (Student s : students) {
            AttendanceRecord r = new AttendanceRecord();
            r.setRollNumber(s.getRollNumber());
            r.setName(s.getName());
            r.setSerialNumber(s.getSerialNumber());
            r.setStatus(s.getStatus().name());
            records.add(r);
        }

        all.put(date.format(DATE_KEY), records);

        try {
            mapper.writeValue(Paths.get(ATTENDANCE_FILE).toFile(), all);
            log.info("Attendance saved for {} ({} students)", date, students.size());
        } catch (IOException e) {
            log.error("Could not save attendance: {}", e.getMessage());
        }
    }

    /** Deletes the attendance record for a given date. Returns true if it existed. */
    public boolean deleteRecordsForDate(LocalDate date) {
        Map<String, List<AttendanceRecord>> all = loadAllRecords();
        String key = date.format(DATE_KEY);
        if (!all.containsKey(key)) return false;
        all.remove(key);
        try {
            mapper.writeValue(Paths.get(ATTENDANCE_FILE).toFile(), all);
            log.info("Attendance deleted for {}", date);
            return true;
        } catch (IOException e) {
            log.error("Could not delete attendance: {}", e.getMessage());
            return false;
        }
    }

    /** Updates a single student's status in the saved file for a given date. */
    public boolean updateStudentStatus(LocalDate date, String rollNumber, String status) {
        Map<String, List<AttendanceRecord>> all = loadAllRecords();
        String key = date.format(DATE_KEY);
        List<AttendanceRecord> records = all.get(key);

        // No records for this date yet — this is a fresh manual session.
        // Bootstrap with the full roster (all ABSENT) so we have something to update into.
        if (records == null) {
            records = bootstrapRoster();
            all.put(key, records);
        }

        String target = normalizeRollNumber(rollNumber);
        if (target == null) return false;
        boolean found = false;
        for (AttendanceRecord r : records) {
            if (target.equals(normalizeRollNumber(r.getRollNumber()))) {
                r.setStatus(status);
                found = true;
                break;
            }
        }

        // Roll not in saved records (shouldn't happen after bootstrap, but guard anyway)
        if (!found) return false;

        try {
            mapper.writeValue(Paths.get(ATTENDANCE_FILE).toFile(), all);
            return true;
        } catch (IOException e) {
            log.error("Could not update attendance: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Builds a default all-ABSENT record list from the roster.
     * Kept here so AttendanceFileService stays self-contained — roster is small and static.
     */
    private List<AttendanceRecord> bootstrapRoster() {
        // Re-use the same data as RosterLoader but without importing it (avoids circular dep).
        // This list must stay in sync with RosterLoader.buildFreshRoster().
        String[][] roster = {
                {"1","23L-3007","Muhammad Abdullah Haider"},
                {"2","23L-3077","Muhammad Manan"},
                {"3","23L-3094","Muhammad Ahmad"},
                {"4","23L-3097","Abdul Muiz"},
                {"5","23L-3102","Muhammad Hassan"},
                {"6","24I-3023","Ali Saad"},
                {"7","24I-3078","Muhammad Umar Ashraf"},
                {"8","24L-2551","Hamna Faisal"},
                {"9","24L-3003","Adina Saqib"},
                {"10","24L-3008","Eman Fatima"},
                {"11","24L-3010","Ahmad Abrar"},
                {"12","24L-3011","Muhammad Moiz Dil"},
                {"13","24L-3012","Abdul Moez"},
                {"14","24L-3018","Muhammad Talha Hamid"},
                {"15","24L-3027","Fatima Kamran"},
                {"16","24L-3031","Ahmed Akhtar"},
                {"17","24L-3034","Muhammad Hammad Mushtaq"},
                {"18","24L-3035","Muhammad Waleed"},
                {"19","24L-3036","Bilal Kashif"},
                {"20","24L-3037","Mahrukh Rehman"},
                {"21","24L-3049","Ahmad Ali Khan"},
                {"22","24L-3050","Saad Mehmood Athar"},
                {"23","24L-3051","Mustafa Salman Ahmed"},
                {"24","24L-3052","Ramsha Khalid"},
                {"25","24L-3054","Muhammad Hanzala Siddique"},
                {"26","24L-3057","Muhammad Shahzaib Zia"},
                {"27","24L-3060","Muhammad Moeed Amir"},
                {"28","24L-3061","Abdullah Tahir"},
                {"29","24L-3067","Sheikh Muhammad Ammar Arif"},
                {"30","24L-3068","Zuhar Faisal"},
                {"31","24L-3072","Suleman Ahmed"},
                {"32","24L-3078","Zainab Sharif"},
                {"33","24L-3079","Maryam Bint E Ashfaq"},
                {"34","24L-3081","Shahzaib Saeed"},
                {"35","24L-3083","Areeba Iqbal"},
                {"36","24L-3088","Kashif Abbas"},
                {"37","24L-3089","Asadullah Nasir"},
                {"38","24L-3090","Bilal Ahmad"},
                {"39","24L-3093","Rabia"},
                {"40","24L-3096","Anoosha Rizwan Vohra"},
                {"41","24L-3097","Manumha Nadeem"},
        };
        List<AttendanceRecord> list = new ArrayList<>();
        for (String[] row : roster) {
            AttendanceRecord r = new AttendanceRecord();
            r.setSerialNumber(Integer.parseInt(row[0]));
            r.setRollNumber(normalizeRollNumber(row[1]));
            r.setName(row[2]);
            r.setStatus("ABSENT");
            list.add(r);
        }
        return list;
    }

    private String normalizeRollNumber(String raw) {
        if (raw == null) return null;
        String compact = raw.trim().toUpperCase().replaceAll("[^A-Z0-9]", "");
        if (!compact.matches("^\\d{2}[A-Z]\\d{4}$")) return null;
        return compact;
    }
}