package com.ikonex.ibs_api.network.infrastructure.service;

import com.ikonex.ibs_api.common.exception.ApiException;
import com.ikonex.ibs_api.networkdevice.client.MikrotikClientManager;
import com.ikonex.ibs_api.networkdevice.client.MikrotikConnection;
import com.ikonex.ibs_api.networkdiscovery.entity.NetworkRouter;
import com.ikonex.ibs_api.networkdiscovery.repository.NetworkRouterRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class ServicePlaneOrchestrator {

    private final MikrotikClientManager mikrotikClientManager;
    private final NetworkRouterRepository networkRouterRepository;

    @Value("${wireguard.server.tunnel-ip:10.8.0.1}")
    private String radiusServerIp;

    @Value("${radius.nas.default-secret:IBS_AAA_Secure_Secret_2026!}")
    private String radiusSecret;

    public void provisionAaaServicePlane(Long routerIdxno, String targetLanInterface) {
        NetworkRouter router = networkRouterRepository.findById(routerIdxno)
                .orElseThrow(() -> new ApiException("Router not found with ID: " + routerIdxno, HttpStatus.NOT_FOUND));

        if (router.getVpnIp() == null || router.getVpnIp().isBlank()) {
            throw new ApiException(
                    "Router '" + router.getName() + "' has no VPN IP assigned. Onboard via WireGuard first.",
                    HttpStatus.PRECONDITION_FAILED
            );
        }

        provisionAaaServicePlane(router, targetLanInterface);
    }

    public void provisionAaaServicePlane(NetworkRouter router, String targetLanInterface) {
        log.info("Provisioning Service Plane (AAA, PPPoE, Hotspot) on Router: {} [{}]", router.getName(), router.getVpnIp());

        try (MikrotikConnection conn = mikrotikClientManager.openConnection(
                router.getVpnIp(),
                router.getApiPort() != null ? router.getApiPort() : 8728,
                router.getRouterUsername(),
                router.getRouterPassword())) {

            List<Map<String, String>> existingRadius = conn.executeCommand("/radius/print");
            for (Map<String, String> entry : existingRadius) {
                String id = entry.get(".id");
                if (id != null) {
                    conn.executeCommand("/radius/remove", "=.id=" + id);
                    log.debug("Removed existing RADIUS entry: {}", id);
                }
            }

            List<Map<String, String>> radiusResult = conn.executeCommand("/radius/add",
                    "=address=" + radiusServerIp,
                    "=secret=" + radiusSecret,
                    "=service=ppp,hotspot",
                    "=timeout=3s"
            );
            checkForError(radiusResult, "add RADIUS server");

            List<Map<String, String>> pppAaaResult = conn.executeCommand("/ppp/aaa/set",
                    "=use-radius=yes",
                    "=accounting=yes",
                    "=interim-update=5m"
            );
            checkForError(pppAaaResult, "configure PPP AAA");

            boolean pppoeExists = conn.executeCommand(
                    "/interface/pppoe-server/server/print",
                    "?service-name=IBS-PPPoE"
            ).stream().anyMatch(s -> "!re".equals(s.get("type")));

            if (!pppoeExists) {
                List<Map<String, String>> pppoeResult = conn.executeCommand(
                        "/interface/pppoe-server/server/add",
                        "=service-name=IBS-PPPoE",
                        "=interface=" + targetLanInterface,
                        "=default-profile=default",
                        "=authentication=pap,chap,mschap1,mschap2",
                        "=disabled=no",
                        "=one-session-per-host=yes"
                );
                checkForError(pppoeResult, "create PPPoE server");
                log.debug("Created PPPoE Server on interface {}", targetLanInterface);
            } else {
                log.debug("PPPoE Server 'IBS-PPPoE' already exists, skipping creation");
            }

            List<Map<String, String>> dnsResult = conn.executeCommand(
                    "/ip/dns/set", "=allow-remote-requests=yes"
            );
            checkForError(dnsResult, "enable DNS remote requests");

            List<Map<String, String>> existingRule = conn.executeCommand(
                    "/ip/firewall/filter/print",
                    "?comment=Block DNS Amplification from WAN"
            );
            boolean ruleExists = existingRule.stream().anyMatch(s -> "!re".equals(s.get("type")));

            if (!ruleExists) {
                List<Map<String, String>> firewallResult = conn.executeCommand(
                        "/ip/firewall/filter/add",
                        "=chain=input",
                        "=in-interface=ether1",
                        "=protocol=udp",
                        "=dst-port=53",
                        "=action=drop",
                        "=comment=Block DNS Amplification from WAN"
                );
                checkForError(firewallResult, "add DNS amplification firewall rule");
            }

            router.setPppoeEnabled(true);
            router.setHotspotEnabled(true);
            router.setNodeStatus("ACTIVE");
            networkRouterRepository.save(router);

            log.info("Successfully provisioned AAA and PPPoE on router {}", router.getName());

        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to provision service plane on router {}", router.getName(), e);
            throw new ApiException(
                    "Service Plane provisioning failed on " + router.getName() + ": " + e.getMessage(),
                    HttpStatus.BAD_GATEWAY
            );
        }
    }

    private void checkForError(List<Map<String, String>> response, String action) throws ApiException {
        for (Map<String, String> sentence : response) {
            if ("!trap".equals(sentence.get("type")) || "!fatal".equals(sentence.get("type"))) {
                throw new ApiException(
                        "MikroTik rejected command during '" + action + "': "
                                + sentence.getOrDefault("=message", "unknown error"),
                        HttpStatus.BAD_GATEWAY
                );
            }
        }
    }
}