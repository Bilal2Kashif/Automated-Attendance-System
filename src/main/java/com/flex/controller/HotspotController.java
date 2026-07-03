package com.flex.controller;

import com.flex.model.ApiResponse;
import com.flex.model.HotspotStatus;
import com.flex.service.HotspotService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/hotspot")
@RequiredArgsConstructor
public class HotspotController {

    private final HotspotService hotspotService;

    @GetMapping("/status")
    public ResponseEntity<ApiResponse<HotspotStatus>> getStatus() {
        return ResponseEntity.ok(ApiResponse.ok("OK", hotspotService.getStatus()));
    }

    @PostMapping("/start")
    public ResponseEntity<ApiResponse<Map<String, String>>> start() {
        String password = hotspotService.startHotspot();
        return ResponseEntity.ok(ApiResponse.ok("Hotspot starting.",
                Map.of("ssid", HotspotService.HOTSPOT_SSID, "password", password)));
    }

    @PostMapping("/stop")
    public ResponseEntity<ApiResponse<Void>> stop() {
        hotspotService.stopHotspot();
        return ResponseEntity.ok(ApiResponse.ok("Hotspot stopping."));
    }
}