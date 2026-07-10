package com.ikonex.ibs_api.network.infrastructure.controller;

import com.ikonex.ibs_api.common.audit.AuditModules;
import com.ikonex.ibs_api.common.response.ApiResponse;
import com.ikonex.ibs_api.common.response.ResponseFactory;
import com.ikonex.ibs_api.network.infrastructure.dto.RouterConnectionRequest;
import com.ikonex.ibs_api.network.infrastructure.dto.RouterOnboardRequest;
import com.ikonex.ibs_api.network.infrastructure.dto.RouterValidationResponse;
import com.ikonex.ibs_api.network.infrastructure.service.InfrastructureService;
import com.ikonex.ibs_api.networkdiscovery.entity.NetworkRouter;
import com.ikonex.ibs_api.networkdiscovery.repository.NetworkRouterRepository;
import com.ikonex.ibs_api.systemsetup.service.AuditLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/network/routers")
@RequiredArgsConstructor
public class RouterOnboardingController {

    private final InfrastructureService infrastructureService;
    private final NetworkRouterRepository networkRouterRepository;
    private final AuditLogService auditLogService;

    @Operation(summary = "Validate router connectivity and extract hardware info", security = @SecurityRequirement(name = "bearerAuth"))
    @PostMapping("/validate-connectivity")
    public ResponseEntity<ApiResponse<RouterValidationResponse>> testAndValidate(@Valid @RequestBody RouterConnectionRequest request) {
        RouterValidationResponse response = infrastructureService.validateRouterConnectivity(request);

        auditLogService.log(
                "anonymous",
                AuditModules.SYSTEM_SETUP,
                "Validate Router Connectivity",
                AuditModules.Action.POST,
                "Validated hardware handshake for " + request.getIpAddress(),
                "/api/v1/network/routers/validate-connectivity",
                true
        );

        return ResponseFactory.success("Hardware handshake validated successfully", response);
    }

    @Operation(summary = "Onboard router to station and persist to topography", security = @SecurityRequirement(name = "bearerAuth"))
    @PostMapping("/onboard")
    public ResponseEntity<ApiResponse<NetworkRouter>> onboard(@Valid @RequestBody RouterOnboardRequest request) {
        NetworkRouter response = infrastructureService.onboardRouter(request);

        auditLogService.log(
                "anonymous",
                AuditModules.SYSTEM_SETUP,
                "Onboard Router",
                AuditModules.Action.POST,
                "Onboarded router " + response.getName() + " to station " + request.getStationIdxno(),
                "/api/v1/network/routers/onboard",
                true
        );

        return ResponseFactory.success("Router successfully onboarded and persisted to topography", response);
    }

    @Operation(summary = "Retrieve all onboarded routers from inventory", security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping
    public ResponseEntity<ApiResponse<List<NetworkRouter>>> getAllRouters() {
        List<NetworkRouter> routers = networkRouterRepository.findAll();

        auditLogService.log(
                "anonymous",
                AuditModules.SYSTEM_SETUP,
                "Get All Routers",
                AuditModules.Action.GET,
                "Retrieved router inventory (" + routers.size() + " routers)",
                "/api/v1/network/routers",
                true
        );

        return ResponseFactory.success("Router inventory retrieved successfully", routers);
    }
}