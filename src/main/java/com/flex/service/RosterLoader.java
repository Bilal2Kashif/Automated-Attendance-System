package com.flex.service;

import com.flex.model.Student;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Responsible solely for providing the pre-registered student roster.
 *
 * <p>Single Responsibility: this class is the one authoritative source of roster data.
 * If the roster ever changes, only this file changes.
 *
 * <p>Each call to {@link #buildFreshRoster()} returns a new list of students with
 * attendance state reset to ABSENT — safe to call at the start of each session.
 */
@Component
public class RosterLoader {

    /**
     * Returns a freshly created student list with all status fields at their defaults.
     * Absent-counts and late-counts are pre-filled from the original attendance sheet.
     */
    public List<Student> buildFreshRoster() {
        List<Student> roster = new ArrayList<>();

        // Args: serialNumber, rollNumber, name, existingAbsences, existingLate
        roster.add(new Student(1,  "23L-3007", "Muhammad Abdullah Haider",      37.5, 0, null, null, false, false));
        roster.add(new Student(2,  "23L-3077", "Muhammad Manan",                 9.0, 0, null, null, false, false));
        roster.add(new Student(3,  "23L-3094", "Muhammad Ahmad",                 3.0, 0, null, null, false, false));
        roster.add(new Student(4,  "23L-3097", "Abdul Muiz",                     7.5, 0, null, null, false, false));
        roster.add(new Student(5,  "23L-3102", "Muhammad Hassan",               12.0, 0, null, null, false, false));
        roster.add(new Student(6,  "24I-3023", "Ali Saad",                       7.5, 0, null, null, false, false));
        roster.add(new Student(7,  "24I-3078", "Muhammad Umar Ashraf",           4.5, 0, null, null, false, false));
        roster.add(new Student(8,  "24L-2551", "Hamna Faisal",                   1.5, 0, null, null, false, false));
        roster.add(new Student(9,  "24L-3003", "Adina Saqib",                    4.5, 0, null, null, false, false));
        roster.add(new Student(10, "24L-3008", "Eman Fatima",                    4.5, 0, null, null, false, false));
        roster.add(new Student(11, "24L-3010", "Ahmad Abrar",                    9.0, 0, null, null, false, false));
        roster.add(new Student(12, "24L-3011", "Muhammad Moiz Dil",              0.0, 0, null, null, false, false));
        roster.add(new Student(13, "24L-3012", "Abdul Moez",                     6.0, 0, null, null, false, false));
        roster.add(new Student(14, "24L-3018", "Muhammad Talha Hamid",           3.0, 0, null, null, false, false));
        roster.add(new Student(15, "24L-3027", "Fatima Kamran",                  3.0, 0, null, null, false, false));
        roster.add(new Student(16, "24L-3031", "Ahmed Akhtar",                   1.5, 0, null, null, false, false));
        roster.add(new Student(17, "24L-3034", "Muhammad Hammad Mushtaq",        7.5, 0, null, null, false, false));
        roster.add(new Student(18, "24L-3035", "Muhammad Waleed",                7.5, 0, null, null, false, false));
        roster.add(new Student(19, "24L-3036", "Bilal Kashif",                   3.0, 0, null, null, false, false));
        roster.add(new Student(20, "24L-3037", "Mahrukh Rehman",                 3.0, 0, null, null, false, false));
        roster.add(new Student(21, "24L-3049", "Ahmad Ali Khan",                 4.5, 0, null, null, false, false));
        roster.add(new Student(22, "24L-3050", "Saad Mehmood Athar",             1.5, 0, null, null, false, false));
        roster.add(new Student(23, "24L-3051", "Mustafa Salman Ahmed",           4.5, 0, null, null, false, false));
        roster.add(new Student(24, "24L-3052", "Ramsha Khalid",                  1.5, 0, null, null, false, false));
        roster.add(new Student(25, "24L-3054", "Muhammad Hanzala Siddique",      1.5, 0, null, null, false, false));
        roster.add(new Student(26, "24L-3057", "Muhammad Shahzaib Zia",          3.0, 0, null, null, false, false));
        roster.add(new Student(27, "24L-3060", "Muhammad Moeed Amir",            1.5, 0, null, null, false, false));
        roster.add(new Student(28, "24L-3061", "Abdullah Tahir",                 3.0, 0, null, null, false, false));
        roster.add(new Student(29, "24L-3067", "Sheikh Muhammad Ammar Arif",     1.5, 0, null, null, false, false));
        roster.add(new Student(30, "24L-3068", "Zuhar Faisal",                   0.0, 0, null, null, false, false));
        roster.add(new Student(31, "24L-3072", "Suleman Ahmed",                  4.5, 0, null, null, false, false));
        roster.add(new Student(32, "24L-3078", "Zainab Sharif",                  3.0, 0, null, null, false, false));
        roster.add(new Student(33, "24L-3079", "Maryam Bint E Ashfaq",           3.0, 0, null, null, false, false));
        roster.add(new Student(34, "24L-3081", "Shahzaib Saeed",                 3.0, 0, null, null, false, false));
        roster.add(new Student(35, "24L-3083", "Areeba Iqbal",                   3.0, 0, null, null, false, false));
        roster.add(new Student(36, "24L-3088", "Kashif Abbas",                   6.0, 0, null, null, false, false));
        roster.add(new Student(37, "24L-3089", "Asadullah Nasir",                1.5, 0, null, null, false, false));
        roster.add(new Student(38, "24L-3090", "Bilal Ahmad",                    6.0, 0, null, null, false, false));
        roster.add(new Student(39, "24L-3093", "Rabia",                          3.0, 0, null, null, false, false));
        roster.add(new Student(40, "24L-3096", "Anoosha Rizwan Vohra",           3.0, 0, null, null, false, false));
        roster.add(new Student(41, "24L-3097", "Manumha Nadeem",                 3.0, 0, null, null, false, false));

        // Reset all session-specific fields to clean defaults
        roster.forEach(s -> {
            s.setRollNumber(normalizeRollNumber(s.getRollNumber()));
            s.setStatus(com.flex.model.AttendanceStatus.ABSENT);
            s.setSubmittedAt(null);
            s.setFlaggedLate(false);
            s.setManuallyEdited(false);
        });

        return roster;
    }

    /**
     * Checks whether a roll number is part of the registered roster.
     * Runs in O(n) — acceptable for n=41.
     */
    public boolean isValidRollNumber(String rollNumber, List<Student> students) {
        String target = normalizeRollNumber(rollNumber);
        if (target == null) return false;
        return students.stream()
            .anyMatch(s -> target.equals(normalizeRollNumber(s.getRollNumber())));
    }

    private String normalizeRollNumber(String raw) {
        if (raw == null) return null;
        String compact = raw.trim().toUpperCase().replaceAll("[^A-Z0-9]", "");
        if (!compact.matches("^\\d{2}[A-Z]\\d{4}$")) return null;
        return compact;
    }
}