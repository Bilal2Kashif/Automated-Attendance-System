package com.flex.service;

import com.flex.model.AttendanceRecord;
import com.flex.model.AttendanceStatus;
import com.flex.model.SessionState;
import com.flex.model.Student;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.*;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class ExcelExportService {

    private static final int COL_SERIAL     = 0;
    private static final int COL_ROLL       = 1;
    private static final int COL_NAME       = 2;
    private static final int COL_FIRST_DATE = 3;

    private static final int WIDTH_SERIAL = 5  * 256;
    private static final int WIDTH_ROLL   = 12 * 256;
    private static final int WIDTH_NAME   = 30 * 256;
    private static final int WIDTH_DATE   = 12 * 256;

    private static final String HEX_PRESENT = "00B050"; // green
    private static final String HEX_ABSENT  = "FF0000"; // red
    private static final String HEX_LATE    = "FF8C00"; // orange
    private static final String HEX_HEADER  = "1E3A5F"; // dark navy

    private static final DateTimeFormatter DATE_FMT      = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FILE_DATE_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    public byte[] generateExcel(SessionState session) throws IOException {
        return generateExcelFromStudents(session.getStudents(), session.getDate() != null ? session.getDate() : LocalDate.now());
    }

    public byte[] generateExcelFromRecords(List<AttendanceRecord> records, LocalDate date) throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            XSSFSheet sheet = workbook.createSheet("Attendance");

            CellStyle headerStyle    = buildHeaderStyle(workbook);
            CellStyle dateTitleStyle = buildDateTitleStyle(workbook);
            CellStyle presentStyle   = buildColorStyle(workbook, HEX_PRESENT);
            CellStyle absentStyle    = buildColorStyle(workbook, HEX_ABSENT);
            CellStyle lateStyle      = buildColorStyle(workbook, HEX_LATE);
            CellStyle normalStyle    = buildNormalStyle(workbook);

            writeHeaderRow(sheet, headerStyle);

            for (int i = 0; i < records.size(); i++) {
                AttendanceRecord r = records.get(i);
                Row row = sheet.createRow(i + 1);
                createCell(row, COL_SERIAL, r.getSerialNumber(), normalStyle);
                createCell(row, COL_ROLL,   r.getRollNumber(),   normalStyle);
                createCell(row, COL_NAME,   r.getName(),         normalStyle);
            }

            String dateLabel = date.format(DATE_FMT);
            Row headerRow = sheet.getRow(0);
            Cell dateCell = headerRow.createCell(COL_FIRST_DATE);
            dateCell.setCellValue(dateLabel);
            dateCell.setCellStyle(dateTitleStyle);

            for (int i = 0; i < records.size(); i++) {
                AttendanceRecord r = records.get(i);
                Row  row  = sheet.getRow(i + 1);
                Cell cell = row.createCell(COL_FIRST_DATE);
                String status = r.getStatus();
                if ("PRESENT".equals(status)) {
                    cell.setCellValue("P");
                    cell.setCellStyle(presentStyle);
                } else if ("LATE".equals(status)) {
                    cell.setCellValue("L");
                    cell.setCellStyle(lateStyle);
                } else {
                    cell.setCellValue("A");
                    cell.setCellStyle(absentStyle);
                }
            }

            sheet.setColumnWidth(COL_SERIAL,     WIDTH_SERIAL);
            sheet.setColumnWidth(COL_ROLL,       WIDTH_ROLL);
            sheet.setColumnWidth(COL_NAME,       WIDTH_NAME);
            sheet.setColumnWidth(COL_FIRST_DATE, WIDTH_DATE);

            workbook.write(out);
            return out.toByteArray();
        }
    }

    private byte[] generateExcelFromStudents(List<Student> students, LocalDate date) throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            XSSFSheet sheet = workbook.createSheet("Attendance");

            CellStyle headerStyle    = buildHeaderStyle(workbook);
            CellStyle dateTitleStyle = buildDateTitleStyle(workbook);
            CellStyle presentStyle   = buildColorStyle(workbook, HEX_PRESENT);
            CellStyle absentStyle    = buildColorStyle(workbook, HEX_ABSENT);
            CellStyle lateStyle      = buildColorStyle(workbook, HEX_LATE);
            CellStyle normalStyle    = buildNormalStyle(workbook);

            writeHeaderRow(sheet, headerStyle);

            for (int i = 0; i < students.size(); i++) {
                writeStudentRow(sheet, students.get(i), i + 1, normalStyle);
            }

            String dateLabel = date.format(DATE_FMT);
            writeDateColumn(sheet, students, COL_FIRST_DATE, dateLabel,
                    dateTitleStyle, presentStyle, absentStyle, lateStyle);

            sheet.setColumnWidth(COL_SERIAL,     WIDTH_SERIAL);
            sheet.setColumnWidth(COL_ROLL,       WIDTH_ROLL);
            sheet.setColumnWidth(COL_NAME,       WIDTH_NAME);
            sheet.setColumnWidth(COL_FIRST_DATE, WIDTH_DATE);

            workbook.write(out);
            log.info("Excel export generated. Students={} date={}", students.size(), dateLabel);
            return out.toByteArray();
        }
    }

    /**
     * Generates a single workbook covering all saved dates.
     * Each date becomes its own column (P / L / A, colour-coded).
     * Students with no record for a date are shown as A (absent).
     *
     * @param allRecords  map of date-string → records, sorted chronologically by the caller
     * @param roster      canonical ordered list of students (used as row order)
     */
    public byte[] generateExcelAllDates(
            Map<LocalDate, List<AttendanceRecord>> allRecords,
            List<AttendanceRecord> roster) throws IOException {

        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            XSSFSheet sheet = workbook.createSheet("Attendance");

            CellStyle headerStyle    = buildHeaderStyle(workbook);
            CellStyle dateTitleStyle = buildDateTitleStyle(workbook);
            CellStyle presentStyle   = buildColorStyle(workbook, HEX_PRESENT);
            CellStyle absentStyle    = buildColorStyle(workbook, HEX_ABSENT);
            CellStyle lateStyle      = buildColorStyle(workbook, HEX_LATE);
            CellStyle normalStyle    = buildNormalStyle(workbook);

            // Header row — fixed columns first, then one per date
            Row headerRow = sheet.createRow(0);
            createCell(headerRow, COL_SERIAL, "S#",           headerStyle);
            createCell(headerRow, COL_ROLL,   "Roll No.",     headerStyle);
            createCell(headerRow, COL_NAME,   "Student Name", headerStyle);

            List<LocalDate> sortedDates = allRecords.keySet().stream()
                    .sorted()
                    .collect(java.util.stream.Collectors.toList());

            for (int d = 0; d < sortedDates.size(); d++) {
                Cell dateCell = headerRow.createCell(COL_FIRST_DATE + d);
                dateCell.setCellValue(sortedDates.get(d).format(DATE_FMT));
                dateCell.setCellStyle(dateTitleStyle);
            }

            // One row per student
            for (int i = 0; i < roster.size(); i++) {
                AttendanceRecord student = roster.get(i);
                Row row = sheet.createRow(i + 1);
                createCell(row, COL_SERIAL, student.getSerialNumber(), normalStyle);
                createCell(row, COL_ROLL,   student.getRollNumber(),   normalStyle);
                createCell(row, COL_NAME,   student.getName(),         normalStyle);

                // Fill status for each date
                for (int d = 0; d < sortedDates.size(); d++) {
                    LocalDate date = sortedDates.get(d);
                    List<AttendanceRecord> dayRecords = allRecords.getOrDefault(date, List.of());
                    String roll = normalizeRoll(student.getRollNumber());

                    String status = dayRecords.stream()
                            .filter(r -> roll.equalsIgnoreCase(normalizeRoll(r.getRollNumber())))
                            .map(AttendanceRecord::getStatus)
                            .findFirst()
                            .orElse("ABSENT");

                    Cell cell = row.createCell(COL_FIRST_DATE + d);
                    if ("PRESENT".equals(status)) {
                        cell.setCellValue("P");
                        cell.setCellStyle(presentStyle);
                    } else if ("LATE".equals(status)) {
                        cell.setCellValue("L");
                        cell.setCellStyle(lateStyle);
                    } else {
                        cell.setCellValue("A");
                        cell.setCellStyle(absentStyle);
                    }
                }
            }

            // Column widths
            sheet.setColumnWidth(COL_SERIAL, WIDTH_SERIAL);
            sheet.setColumnWidth(COL_ROLL,   WIDTH_ROLL);
            sheet.setColumnWidth(COL_NAME,   WIDTH_NAME);
            for (int d = 0; d < sortedDates.size(); d++) {
                sheet.setColumnWidth(COL_FIRST_DATE + d, WIDTH_DATE);
            }

            workbook.write(out);
            log.info("Full export generated. Dates={} Students={}", sortedDates.size(), roster.size());
            return out.toByteArray();
        }
    }

    public String buildFileName(LocalDate date) {
        return "Attendance_" + date.format(FILE_DATE_FMT) + ".xlsx";
    }

    public String buildFileNameAll() {
        return "Attendance_All_" + LocalDate.now().format(FILE_DATE_FMT) + ".xlsx";
    }

    // Legacy overload kept for any callers that don't pass a date

    private void writeHeaderRow(XSSFSheet sheet, CellStyle style) {
        Row header = sheet.createRow(0);
        String[] headers = {"S#", "Roll No.", "Student Name"};
        for (int col = 0; col < headers.length; col++) {
            Cell cell = header.createCell(col);
            cell.setCellValue(headers[col]);
            cell.setCellStyle(style);
        }
    }

    private void writeStudentRow(XSSFSheet sheet, Student student, int rowIndex, CellStyle style) {
        Row row = sheet.createRow(rowIndex);
        createCell(row, COL_SERIAL, student.getSerialNumber(), style);
        createCell(row, COL_ROLL,   student.getRollNumber(),   style);
        createCell(row, COL_NAME,   student.getName(),         style);
    }

    private void writeDateColumn(XSSFSheet sheet, List<Student> students,
                                 int col, String dateLabel,
                                 CellStyle titleStyle,
                                 CellStyle presentStyle, CellStyle absentStyle, CellStyle lateStyle) {
        Row headerRow = sheet.getRow(0);
        Cell dateCell = headerRow.createCell(col);
        dateCell.setCellValue(dateLabel);
        dateCell.setCellStyle(titleStyle);

        for (int i = 0; i < students.size(); i++) {
            Student student = students.get(i);
            Row  row  = sheet.getRow(i + 1);
            Cell cell = row.createCell(col);

            AttendanceStatus st = student.getStatus();
            if (st == AttendanceStatus.PRESENT) {
                cell.setCellValue("P");
                cell.setCellStyle(presentStyle);
            } else if (st == AttendanceStatus.LATE) {
                cell.setCellValue("L");
                cell.setCellStyle(lateStyle);
            } else {
                cell.setCellValue("A");
                cell.setCellStyle(absentStyle);
            }
        }
    }

    private CellStyle buildHeaderStyle(XSSFWorkbook wb) {
        XSSFCellStyle style = wb.createCellStyle();
        style.setFillForegroundColor(new XSSFColor(hexToBytes(HEX_HEADER), null));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        XSSFFont font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        setBorder(style);
        return style;
    }

    private CellStyle buildDateTitleStyle(XSSFWorkbook wb) {
        XSSFCellStyle style = (XSSFCellStyle) wb.createCellStyle();
        style.setAlignment(HorizontalAlignment.CENTER);
        XSSFFont font = wb.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 11);
        style.setFont(font);
        setBorder(style);
        return style;
    }

    private CellStyle buildColorStyle(XSSFWorkbook wb, String hex) {
        XSSFCellStyle style = wb.createCellStyle();
        style.setFillForegroundColor(new XSSFColor(hexToBytes(hex), null));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        XSSFFont font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        setBorder(style);
        return style;
    }

    private CellStyle buildNormalStyle(XSSFWorkbook wb) {
        CellStyle style = wb.createCellStyle();
        setBorder(style);
        return style;
    }

    private void setBorder(CellStyle style) {
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
    }

    private void createCell(Row row, int col, Object value, CellStyle style) {
        Cell cell = row.createCell(col);
        if (value instanceof String)  cell.setCellValue((String) value);
        if (value instanceof Integer) cell.setCellValue((Integer) value);
        cell.setCellStyle(style);
    }

    private byte[] hexToBytes(String hex) {
        int r = Integer.parseInt(hex.substring(0, 2), 16);
        int g = Integer.parseInt(hex.substring(2, 4), 16);
        int b = Integer.parseInt(hex.substring(4, 6), 16);
        return new byte[]{(byte) r, (byte) g, (byte) b};
    }

    /** Strips all non-alphanumeric characters so "23L-3007" and "23L3007" compare equal. */
    private String normalizeRoll(String raw) {
        if (raw == null) return "";
        return raw.toUpperCase().replaceAll("[^A-Z0-9]", "");
    }
}