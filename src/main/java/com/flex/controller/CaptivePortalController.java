package com.flex.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Spoofs internet-connectivity probes sent by Android when a device connects
 * to a WiFi network with no real internet access.
 *
 * <p>Android probes these paths on connect. If it gets the right response it
 * stops warning "Connected, no internet" and stays on the network.
 *
 * <p>iOS probes captive.apple.com which requires DNS interception to spoof —
 * that is out of scope. iOS users on a hotspot without internet will need to
 * manually dismiss the "no internet" prompt and tap "Use Without Internet".
 * If the laptop has ethernet/internet the hotspot shares it automatically and
 * neither platform complains at all.
 */
@RestController
public class CaptivePortalController {

    // Android AOSP / stock Google check
    @GetMapping("/generate_204")
    public ResponseEntity<Void> generate204() {
        return ResponseEntity.noContent().build();
    }

    // Android fallback (used by some ROMs)
    @GetMapping("/connectivity-check.html")
    public ResponseEntity<String> connectivityCheck() {
        return ResponseEntity.ok("Generated204");
    }

    // Xiaomi / MIUI check
    @GetMapping("/miui/c")
    public ResponseEntity<Void> miuiCheck() {
        return ResponseEntity.noContent().build();
    }

    // Samsung check
    @GetMapping("/connecttest.txt")
    public ResponseEntity<String> samsungCheck() {
        return ResponseEntity.ok("Microsoft Connect Test");
    }

    // Windows connectivity check (in case a student is on a laptop)
    @GetMapping("/ncsi.txt")
    public ResponseEntity<String> ncsiCheck() {
        return ResponseEntity.ok("Microsoft NCSI");
    }
}