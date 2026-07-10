package com.ikonex.ibs_api.network.monitoring.service;

import com.ikonex.ibs_api.network.monitoring.entity.RouterHealthSnapshot;
import com.ikonex.ibs_api.network.monitoring.event.RouterTelemetryEvent;
import com.ikonex.ibs_api.network.monitoring.repository.RouterHealthSnapshotRepository;
import com.ikonex.ibs_api.networkdevice.client.MikrotikClientManager;
import com.ikonex.ibs_api.networkdevice.client.MikrotikConnection;
import com.ikonex.ibs_api.networkdiscovery.entity.NetworkRouter;
import com.ikonex.ibs_api.networkdiscovery.repository.NetworkRouterRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class RouterTelemetryWorker {

    private static final int DEFAULT_API_PORT = 8728;

    private final MikrotikClientManager mikrotikClientManager;
    private final RouterHealthSnapshotRepository snapshotRepository;
    private final NetworkRouterRepository routerRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Async("taskExecutor")
    public void pollRouterAsynchronously(NetworkRouter router) {
        long startTime = System.currentTimeMillis();
        int apiPort = router.getApiPort() != null ? router.getApiPort() : DEFAULT_API_PORT;

        try (MikrotikConnection conn = mikrotikClientManager.openConnection(
                router.getIpAddress(),
                apiPort,
                router.getRouterUsername(),
                router.getRouterPassword())) {

            long latencyMs = System.currentTimeMillis() - startTime;

            List<Map<String, String>> resources = conn.executeCommand("/system/resource/print");
            if (resources.isEmpty()) {
                throw new IllegalStateException("Telemetry check returned empty resource map");
            }
            Map<String, String> sysInfo = resources.get(0);

            BigDecimal temperature = BigDecimal.ZERO;
            try {
                List<Map<String, String>> healthData = conn.executeCommand("/system/health/print");
                if (!healthData.isEmpty()) {
                    String tempStr = healthData.get(0).get("temperature");
                    if (tempStr != null) {
                        temperature = new BigDecimal(tempStr);
                    }
                }
            } catch (Exception e) {
                log.debug("Temperature sensor not available on router {}: {}", router.getName(), e.getMessage());
            }

            List<Map<String, String>> pppoeData = conn.executeCommand("/ppp/active/print", "=.proplist=.id");
            int activePppoe = pppoeData.size();

            List<Map<String, String>> hotspotData = conn.executeCommand("/ip/hotspot/active/print", "=.proplist=.id");
            int activeHotspot = hotspotData.size();

            RouterHealthSnapshot snapshot = RouterHealthSnapshot.builder()
                    .routerId(router.getIdxno())
                    .cpuUsage(Integer.parseInt(sysInfo.getOrDefault("cpu-load", "0")))
                    .totalMemory(Long.parseLong(sysInfo.getOrDefault("total-memory", "0")))
                    .freeMemory(Long.parseLong(sysInfo.getOrDefault("free-memory", "0")))
                    .activePppoeSessions(activePppoe)
                    .activeHotspotSessions(activeHotspot)
                    .uptime(sysInfo.getOrDefault("uptime", "00:00:00"))
                    .latencyMs((int) latencyMs)
                    .temperature(temperature)
                    .build();

            RouterHealthSnapshot saved = snapshotRepository.save(snapshot);

            if (router.getStatus() == null || !router.getStatus()) {
                router.setStatus(true);
                routerRepository.save(router);
            }

            eventPublisher.publishEvent(new RouterTelemetryEvent(this, saved));
            log.debug("Telemetry saved for router {} ({}ms)", router.getName(), latencyMs);

        } catch (Exception e) {
            log.warn("Telemetry polling failed for router [{} | {}]: {}",
                    router.getName(), router.getIpAddress(), e.getMessage());

            if (router.getStatus() == null || router.getStatus()) {
                router.setStatus(false);
                routerRepository.save(router);
            }
        }
    }
}
