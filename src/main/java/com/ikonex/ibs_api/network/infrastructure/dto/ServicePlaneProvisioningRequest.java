package com.ikonex.ibs_api.network.infrastructure.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ServicePlaneProvisioningRequest {

    @NotBlank(message = "Target LAN interface is required (e.g., bridge-local)")
    private String targetLanInterface;
}