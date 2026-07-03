package com.flex.model;

import lombok.Data;

/**
 * Snapshot of the Windows mobile hotspot state.
 * State values mirror TetheringOperationalState: "On", "Off", "InTransition".
 */
@Data
public class HotspotStatus {
    private String  state;        // "On", "Off", "InTransition", "Unavailable"
    private int     clientCount;
    private String  ssid;
    private String  password;
    private boolean hasInternet;
}