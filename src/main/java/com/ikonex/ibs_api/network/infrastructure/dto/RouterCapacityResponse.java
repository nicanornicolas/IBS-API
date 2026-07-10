package com.ikonex.ibs_api.network.infrastructure.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RouterCapacityResponse {
    private Long id;
    private String name;
    private String ipAddress;
    private int currentSessions;
    private int maxSessions;
    private int cpuUsage;
    private double loadFactor;
    private String healthStatus;
}