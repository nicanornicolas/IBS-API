package com.ikonex.ibs_api.networkdiscovery.dto;

import lombok.Builder;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class MikrotikTopologyDto {

    private UUID id;

    private String name;

    private String ipAddress;

    @Builder.Default
    private List<TopologyNodeDto> children =
            new ArrayList<>();
}