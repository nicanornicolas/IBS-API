package com.ikonex.ibs_api.network.monitoring.scheduler;

import com.ikonex.ibs_api.network.monitoring.service.RouterTelemetryWorker;
import com.ikonex.ibs_api.networkdiscovery.entity.NetworkRouter;
import com.ikonex.ibs_api.networkdiscovery.repository.NetworkRouterRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class RouterHealthScheduler {

    private final NetworkRouterRepository routerRepository;
    private final RouterTelemetryWorker telemetryWorker;

    @Scheduled(fixedRateString = "30000")
    public void executeHealthPolling() {
        List<NetworkRouter> activeRouters = routerRepository.findByStatusTrue();
        log.info("Initiating telemetry polling for {} active routers", activeRouters.size());

        for (NetworkRouter router : activeRouters) {
            telemetryWorker.pollRouterAsynchronously(router);
        }
    }
}
