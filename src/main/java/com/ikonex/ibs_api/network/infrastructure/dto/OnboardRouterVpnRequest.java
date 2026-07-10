package com.ikonex.ibs_api.network.infrastructure.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class OnboardRouterVpnRequest {

    @NotBlank(message = "Router name is required")
    private String routerName;

    @NotBlank(message = "MikroTik WireGuard public key is required")
    private String mikrotikPublicKey;

    private Long stationIdxno;
    private String location;
    private String region;
    private String description;
}
