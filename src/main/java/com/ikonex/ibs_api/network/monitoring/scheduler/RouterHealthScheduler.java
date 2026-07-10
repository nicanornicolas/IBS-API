package com.ikonex.ibs_api.network.monitoring.scheduler;

import com.ikonex.ibs_api.network.monitoring.entity.RouterHealthSnapshot;
import com.ikonex.ibs_api.network.monitoring.event.RouterTelemetryEvent;
import com.ikonex.ibs_api.network.monitoring.repository.RouterHealthSnapshotRepository;
import com.ikonex.ibs_api.networkdevice.client.MikrotikClient;
import com.ikonex.ibs_api.networkdiscovery.entity.NetworkRouter;
import com.ikonex.ibs_api.networkdiscovery.repository.NetworkRouterRepository;
import com.ikonex.ibs_api.networkdevice.util.AesEncryptionUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class RouterHealthScheduler {

    private final NetworkRouterRepository routerRepository;
    private final RouterHealthSnapshotRepository snapshotRepository;
    private final AesEncryptionUtil aesEncryptionUtil;
    private final ApplicationEventPublisher eventPublisher;

    // Background orchestrator firing every 30 seconds
    @Scheduled(fixedDelay = 30000)
    public void executeTelemetryLoop() {
        List<NetworkRouter> routers = routerRepository.findAll();
        log.info("Executing telemetry polling loop for {} registered routers", routers.size());

        for (NetworkRouter router : routers) {
            // Process each router in a separate thread to prevent blocking
            pollSingleRouterAsynchronously(router);
        }
    }

    @Async("taskExecutor")
    protected void pollSingleRouterAsynchronously(NetworkRouter router) {
        long startTime = System.currentTimeMillis();
        // Create new MikrotikClient instance per router to avoid socket sharing across threads
        MikrotikClient client = new MikrotikClient();
        
        try {
            // 1. Decrypt router credentials securely
            String decryptedPassword = aesEncryptionUtil.decrypt(router.getRouterPassword());
            
            // 2. Open TCP connection (Port 8728) with timeout
            client.connect(router.getIpAddress(), 8728, router.getRouterUsername(), decryptedPassword);

            // 3. Query CPU, Memory, and Uptime parameters
            List<Map<String, String>> resources = client.executeCommand("/system/resource/print");
            if (resources.isEmpty()) {
                throw new IllegalStateException("Telemetry check returned empty resource map");
            }
            Map<String, String> sysInfo = resources.get(0);

            // 4. Query active PPPoE broadband connections
            List<Map<String, String>> activePppoeResult = client.executeCommand("/ppp/active/print");
            int pppoeSessions = activePppoeResult.size();

            // 5. Query active Hotspot active connections
            List<Map<String, String>> activeHotspotResult = client.executeCommand("/ip/hotspot/active/print");
            int hotspotSessions = activeHotspotResult.size();

            // 6. Gracefully release raw socket resources
            client.disconnect();

            long latency = System.currentTimeMillis() - startTime;

            // 7. Store Immutable diagnostic state
            RouterHealthSnapshot snapshot = RouterHealthSnapshot.builder()
                    .routerId(router.getIdxno())
                    .cpuUsage(Integer.parseInt(sysInfo.getOrDefault("cpu-load", "0")))
                    .totalMemory(Long.parseLong(sysInfo.getOrDefault("total-memory", "0")))
                    .freeMemory(Long.parseLong(sysInfo.getOrDefault("free-memory", "0")))
                    .activePppoeSessions(pppoeSessions)
                    .activeHotspotSessions(hotspotSessions)
                    .uptime(sysInfo.getOrDefault("uptime", "00:00:00"))
                    .latencyMs((int) latency)
                    .temperature(new BigDecimal("0.00")) // Updated if board-temperature exists
                    .build();

            RouterHealthSnapshot saved = snapshotRepository.save(snapshot);
            
            // 8. Update main router registry status to ONLINE
            if (router.getStatus() == null || !router.getStatus()) {
                router.setStatus(true);
                routerRepository.save(router);
            }

            // 9. Fire reactive event to active browser clients
            eventPublisher.publishEvent(new RouterTelemetryEvent(this, saved));

        } catch (Exception e) {
            log.error("Telemetry failed for router [{} | {}]: {}", router.getName(), router.getIpAddress(), e.getMessage());
            
            // On connection failure, update router status to OFFLINE
            if (router.getStatus() == null || router.getStatus()) {
                router.setStatus(false);
                routerRepository.save(router);
            }
        } finally {
            // Ensure socket is closed even on error
            try {
                client.disconnect();
            } catch (Exception ignored) {}
        }
    }
}
