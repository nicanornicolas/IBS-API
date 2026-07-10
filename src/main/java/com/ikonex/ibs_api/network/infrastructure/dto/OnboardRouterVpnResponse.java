package com.ikonex.ibs_api.network.infrastructure.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class OnboardRouterVpnResponse {
    private Long routerIdxno;
    private String routerName;
    private String vpnIp;
    private String wireguardPublicKey;
    private String ztpScript;
}
