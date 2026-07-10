package com.ikonex.ibs_api.network.infrastructure.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.UUID;

@Data
public class SubscriberProvisioningRequest {
    @NotNull(message = "Customer ID is required")
    private UUID customerId;

    @NotNull(message = "Subscription ID is required")
    private UUID subscriptionId;

    @NotNull(message = "Physical Station POP assignment is required")
    private Long stationIdxno;

    @NotBlank(message = "PPPoE Username is required")
    private String pppoeUsername;

    @NotBlank(message = "PPPoE Password is required")
    private String pppoePassword;
}