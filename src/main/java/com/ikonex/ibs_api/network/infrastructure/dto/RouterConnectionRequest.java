package com.ikonex.ibs_api.network.infrastructure.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RouterConnectionRequest {
    @NotBlank(message = "IP Address is required")
    private String ipAddress;

    @Min(1)
    @Max(65535)
    private int port = 8728;

    @NotBlank(message = "Username is required")
    private String username;

    @NotBlank(message = "Password is required")
    private String password;
}