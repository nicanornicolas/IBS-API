package com.ikonex.ibs_api.network.monitoring.controller;

import com.ikonex.ibs_api.common.response.ApiResponse;
import com.ikonex.ibs_api.common.response.ResponseFactory;
import com.ikonex.ibs_api.network.monitoring.entity.RouterHealthSnapshot;
import com.ikonex.ibs_api.network.monitoring.event.RouterTelemetryEvent;
import com.ikonex.ibs_api.network.monitoring.repository.RouterHealthSnapshotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/v1/network/monitoring")
@RequiredArgsConstructor
@Slf4j
public class RouterMonitoringController {

    private final RouterHealthSnapshotRepository snapshotRepository;
    
    // Concurrent map to hold active Next.js server connection pipelines
    private final Map<Long, SseEmitter> activeEmitters = new ConcurrentHashMap<>();

    // --- REST HISTORICAL DATA ---

    @GetMapping("/router/{routerId}/history")
    public ResponseEntity<ApiResponse<List<RouterHealthSnapshot>>> getHistoricalMetrics(
            @PathVariable Long routerId,
            @RequestParam(value = "limit", defaultValue = "30") int limit) {
        
        List<RouterHealthSnapshot> history = snapshotRepository.findByRouterIdOrderByCreatedAtDesc(
                routerId, PageRequest.of(0, limit)
        );
        return ResponseFactory.success("Historical telemetry retrieved successfully", history);
    }

    @GetMapping("/router/{routerId}/latest")
    public ResponseEntity<ApiResponse<RouterHealthSnapshot>> getLatestMetric(@PathVariable Long routerId) {
        RouterHealthSnapshot latest = snapshotRepository.findLatestByRouterId(routerId);
        return ResponseFactory.success("Latest diagnostic metrics retrieved", latest);
    }

    // --- LIVE SSE REAL-TIME STREAM ---

    @GetMapping(value = "/router/{routerId}/live", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter registerLiveTelemetryStream(@PathVariable Long routerId) {
        // Enforce 10-minute maximum timeout window for active browser session connection
        SseEmitter emitter = new SseEmitter(600000L);
        
        activeEmitters.put(routerId, emitter);

        emitter.onCompletion(() -> {
            log.debug("SSE emitter completed for router {}", routerId);
            activeEmitters.remove(routerId);
        });
        emitter.onTimeout(() -> {
            log.debug("SSE emitter timed out for router {}", routerId);
            activeEmitters.remove(routerId);
        });
        emitter.onError((e) -> {
            log.debug("SSE emitter error for router {}: {}", routerId, e.getMessage());
            activeEmitters.remove(routerId);
        });

        // Send baseline connection confirmation frame to satisfy browser handshakes
        try {
            emitter.send(SseEmitter.event()
                    .name("CONNECTED")
                    .data("Live telemetry stream established safely. Ready."));
        } catch (IOException e) {
            log.warn("Failed to send initial SSE message for router {}: {}", routerId, e.getMessage());
            activeEmitters.remove(routerId);
        }

        return emitter;
    }

    // Capture background events asynchronously and pipe to corresponding active browser context
    @EventListener
    public void handleTelemetryEvent(RouterTelemetryEvent event) {
        RouterHealthSnapshot snapshot = event.getSnapshot();
        SseEmitter emitter = activeEmitters.get(snapshot.getRouterId());
        
        if (emitter != null) {
            try {
                emitter.send(SseEmitter.event()
                        .name("TELEMETRY")
                        .data(snapshot));
            } catch (IOException e) {
                // Connection severed by browser, drop emitter cleanly
                log.debug("SSE connection lost for router {}: {}", snapshot.getRouterId(), e.getMessage());
                activeEmitters.remove(snapshot.getRouterId());
            }
        }
    }
}
