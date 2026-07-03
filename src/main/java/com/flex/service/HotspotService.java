package com.flex.service;

import com.flex.model.HotspotStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * Manages the Windows mobile hotspot via PowerShell scripts.
 *
 * <p>Scripts live at scripts/ relative to the working directory (the project root
 * when run via Maven, or the jar directory when run standalone).
 *
 * <p>Internet detection is done before starting the hotspot so we know whether to
 * also activate the captive-portal spoofing response.
 */
@Slf4j
@Service
public class HotspotService {

    private static final String SCRIPTS_DIR = "scripts/";

    /** Fixed SSID — students connect to this name every class. */
    public static final String HOTSPOT_SSID = "FlexAttendance";

    /** Cached last-known state so the UI can poll without hammering PowerShell. */
    private volatile HotspotStatus cachedStatus = defaultStatus();

    /** Password used for the current/last session. */
    private volatile String currentPassword = "";

    // ── Public API ────────────────────────────────────────────────────────────

    /**
     * Generates a session-unique password and starts the hotspot.
     * Format: flex + ddMM + random 2-digit number, e.g. "flex070534"
     */
    public String startHotspot() {
        String password = generatePassword();
        currentPassword = password;
        try {
            runScript("startHotspot.ps1", HOTSPOT_SSID, password);
            log.info("Hotspot start requested. SSID={} password={}", HOTSPOT_SSID, password);
        } catch (IOException e) {
            log.error("Failed to start hotspot: {}", e.getMessage());
        }
        return password;
    }

    public void stopHotspot() {
        try {
            runScript("stopHotspot.ps1");
            log.info("Hotspot stop requested.");
        } catch (IOException e) {
            log.error("Failed to stop hotspot: {}", e.getMessage());
        }
    }

    /**
     * Returns the current hotspot status by running getHotspotStatus.ps1.
     * Falls back to last cached state on error so UI stays responsive.
     */
    public HotspotStatus getStatus() {
        try {
            String output = runScriptAndCapture("getHotspotStatus.ps1");
            String[] lines = output.trim().split("\\r?\\n");
            HotspotStatus status = new HotspotStatus();
            status.setState(lines.length > 0 ? lines[0].trim() : "Off");
            status.setClientCount(lines.length > 1 ? parseIntSafe(lines[1].trim()) : 0);
            status.setSsid(HOTSPOT_SSID);
            status.setPassword(currentPassword);
            status.setHasInternet(checkInternet());
            cachedStatus = status;
            return status;
        } catch (IOException e) {
            log.warn("Could not read hotspot status: {}", e.getMessage());
            // Return cached rather than failing the UI
            cachedStatus.setPassword(currentPassword);
            return cachedStatus;
        }
    }

    public String getCurrentPassword() { return currentPassword; }

    /**
     * Checks whether the machine has internet access by hitting a reliable endpoint.
     * Used to decide whether the captive-portal spoof needs to activate.
     */
    public boolean checkInternet() {
        try {
            HttpURLConnection conn = (HttpURLConnection)
                    new URL("http://clients3.google.com/generate_204").openConnection();
            conn.setConnectTimeout(2000);
            conn.setReadTimeout(2000);
            conn.setRequestMethod("GET");
            int code = conn.getResponseCode();
            conn.disconnect();
            return code == 204;
        } catch (Exception e) {
            return false;
        }
    }

    // ── Internal helpers ──────────────────────────────────────────────────────

    private String generatePassword() {
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("ddMM"));
        int rand = 10 + new Random().nextInt(90);
        return "flex" + datePart + rand;
    }

    private void runScript(String scriptName, String... args) throws IOException {
        List<String> cmd = buildCommand(scriptName, args);
        Process proc = new ProcessBuilder(cmd)
                .redirectErrorStream(true)
                .start();
        // Drain stdout so the process doesn't block
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(proc.getInputStream()))) {
            reader.lines().forEach(l -> log.debug("[PS] {}", l));
        }
        try { proc.waitFor(); } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private String runScriptAndCapture(String scriptName, String... args) throws IOException {
        List<String> cmd = buildCommand(scriptName, args);
        Process proc = new ProcessBuilder(cmd)
                .redirectErrorStream(true)
                .start();
        String output;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(proc.getInputStream()))) {
            output = reader.lines().collect(Collectors.joining("\n"));
        }
        try { proc.waitFor(); } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return output;
    }

    private List<String> buildCommand(String scriptName, String... args) {
        List<String> cmd = new ArrayList<>();
        cmd.add("powershell");
        cmd.add("-ExecutionPolicy"); cmd.add("Bypass");
        cmd.add("-NonInteractive");
        cmd.add("-File"); cmd.add(SCRIPTS_DIR + scriptName);
        for (String arg : args) cmd.add(arg);
        return cmd;
    }

    private int parseIntSafe(String s) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return 0; }
    }

    private static HotspotStatus defaultStatus() {
        HotspotStatus s = new HotspotStatus();
        s.setState("Off");
        s.setClientCount(0);
        s.setSsid(HOTSPOT_SSID);
        s.setPassword("");
        s.setHasInternet(false);
        return s;
    }
}