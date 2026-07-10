package com.ikonex.ibs_api.network.infrastructure.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RouterOnboardRequest {
    @NotBlank(message = "IP Address is required")
    private String ipAddress;

    private int port = 8728;

    @NotBlank(message = "Username is required")
    private String username;

    @NotBlank(message = "Password is required")
    private String password;

    @NotNull(message = "Station assignment is required")
    private Long stationIdxno;

    @NotBlank(message = "Router role is required")
    private String routerRole;

    private boolean pppoeEnabled;
    private boolean hotspotEnabled;
    private boolean monitoringEnabled;
}