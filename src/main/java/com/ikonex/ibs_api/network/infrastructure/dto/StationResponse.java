package com.ikonex.ibs_api.network.infrastructure.dto;

import lombok.*;
import java.time.ZonedDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StationResponse {
    private Long idxno;
    private Long locationIdxno;
    private String locationName;
    private String name;
    private String powerType;
    private String backhaulType;
    private Boolean isActive;
    private ZonedDateTime createdAt;
}