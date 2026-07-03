package com.flex.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.Inet4Address;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Collections;

/**
 * Detects the machine's LAN IP address and current WiFi SSID.
 *
 * SSID detection uses OS-specific shell commands:
 *   Windows : netsh wlan show interfaces
 *   macOS   : /System/Library/PrivateFrameworks/Apple80211.framework/
 *              Versions/Current/Resources/airport -I
 *   Linux   : iwgetid -r
 *
 * The password is intentionally never read — the OS blocks it without
 * admin elevation and we never need it server-side.
 */
@Slf4j
@Service
public class NetworkInfoService {

    private static final String FALLBACK_IP   = "localhost";
    private static final String FALLBACK_SSID = "";

    // ── IP detection ──────────────────────────────────────────────────────────

    public String getLocalIpAddress() {
        try {
            for (NetworkInterface iface : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!iface.isUp() || iface.isLoopback() || iface.isVirtual()) continue;
                for (java.net.InetAddress addr : Collections.list(iface.getInetAddresses())) {
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        log.debug("Detected local IP: {}", addr.getHostAddress());
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (SocketException e) {
            log.warn("Could not detect local IP: {}", e.getMessage());
        }
        return FALLBACK_IP;
    }

    // ── SSID detection ────────────────────────────────────────────────────────

    /**
     * Returns the SSID of the WiFi network the machine is currently connected to,
     * or an empty string if detection fails or no WiFi is active.
     */
    public String getCurrentSsid() {
        String os = System.getProperty("os.name", "").toLowerCase();
        try {
            if (os.contains("win")) {
                return detectSsidWindows();
            } else if (os.contains("mac")) {
                return detectSsidMac();
            } else {
                return detectSsidLinux();
            }
        } catch (Exception e) {
            log.warn("Could not detect SSID: {}", e.getMessage());
            return FALLBACK_SSID;
        }
    }

    private String detectSsidWindows() throws Exception {
        Process process = Runtime.getRuntime().exec("netsh wlan show interfaces");
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                // English Windows: "SSID                   : MyNetwork"
                // We match the line that starts with "SSID" but NOT "BSSID"
                if (line.startsWith("SSID") && !line.startsWith("BSSID")) {
                    int colon = line.indexOf(':');
                    if (colon >= 0) {
                        String ssid = line.substring(colon + 1).trim();
                        if (!ssid.isEmpty()) {
                            log.debug("Detected SSID (Windows): {}", ssid);
                            return ssid;
                        }
                    }
                }
            }
        }
        return FALLBACK_SSID;
    }

    private String detectSsidMac() throws Exception {
        String[] cmd = {
                "/System/Library/PrivateFrameworks/Apple80211.framework" +
                        "/Versions/Current/Resources/airport", "-I"
        };
        Process process = Runtime.getRuntime().exec(cmd);
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("SSID:")) {
                    String ssid = line.substring(5).trim();
                    if (!ssid.isEmpty()) {
                        log.debug("Detected SSID (macOS): {}", ssid);
                        return ssid;
                    }
                }
            }
        }
        return FALLBACK_SSID;
    }

    private String detectSsidLinux() throws Exception {
        Process process = Runtime.getRuntime().exec("iwgetid -r");
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream()))) {
            String ssid = reader.readLine();
            if (ssid != null) ssid = ssid.trim();
            if (ssid != null && !ssid.isEmpty()) {
                log.debug("Detected SSID (Linux): {}", ssid);
                return ssid;
            }
        }
        return FALLBACK_SSID;
    }
}