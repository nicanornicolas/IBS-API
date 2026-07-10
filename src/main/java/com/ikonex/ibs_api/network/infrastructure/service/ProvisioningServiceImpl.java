package com.ikonex.ibs_api.network.infrastructure.service;

import com.ikonex.ibs_api.common.exception.ApiException;
import com.ikonex.ibs_api.network.infrastructure.dto.SubscriberProvisioningRequest;
import com.ikonex.ibs_api.networkdevice.client.MikrotikClient;
import com.ikonex.ibs_api.networkdiscovery.entity.NetworkRouter;
import com.ikonex.ibs_api.networkdevice.util.AesEncryptionUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProvisioningServiceImpl implements ProvisioningService {

    private final CapacityService capacityService;
    private final AesEncryptionUtil aesEncryptionUtil;
    private final MikrotikClient mikrotikClient;

    @Override
    @Async
    @Transactional
    public void provisionSubscriberPppoe(SubscriberProvisioningRequest request) {
        NetworkRouter optimalRouter = capacityService.selectLeastLoadedRouter(request.getStationIdxno(), "PPPOE");
        log.info("Provisioning target chosen for customer {}: Router [{} | {}]",
                request.getPppoeUsername(), optimalRouter.getName(), optimalRouter.getIpAddress());

        try {
            String decryptedPassword = aesEncryptionUtil.decrypt(optimalRouter.getRouterPassword());

            mikrotikClient.connect(optimalRouter.getIpAddress(), 8728, optimalRouter.getRouterUsername(), decryptedPassword);

            List<Map<String, String>> existingSecret = mikrotikClient.executeCommand(
                    "/ppp/secret/print",
                    "?name=" + request.getPppoeUsername()
            );

            if (existingSecret.isEmpty()) {
                mikrotikClient.executeCommand(
                        "/ppp/secret/add",
                        "=name=" + request.getPppoeUsername(),
                        "=password=" + request.getPppoePassword(),
                        "=service=pppoe",
                        "=profile=default"
                );
                log.info("Live PPPoE tunnel secret successfully created on router {}", optimalRouter.getName());
            } else {
                log.warn("PPPoE secret for {} already present on router. Skipping live creation.", request.getPppoeUsername());
            }

            mikrotikClient.disconnect();

        } catch (Exception e) {
            log.error("Zero-Touch Provisioning failed over API: {}", e.getMessage());
            throw new ApiException(
                    "Network hardware transaction rejected: " + e.getMessage(),
                    HttpStatus.BAD_GATEWAY
            );
        }
    }
}