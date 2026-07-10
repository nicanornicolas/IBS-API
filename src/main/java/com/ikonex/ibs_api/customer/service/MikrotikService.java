package com.ikonex.ibs_api.customer.service;

import com.ikonex.ibs_api.customer.entity.PppoeAccount;
import com.ikonex.ibs_api.customer.repository.PppoeAccountRepository;
import com.ikonex.ibs_api.networkdevice.client.MikrotikClientManager;
import com.ikonex.ibs_api.networkdevice.client.MikrotikConnection;
import com.ikonex.ibs_api.networkdevice.entity.NetworkDevice;
import com.ikonex.ibs_api.networkdevice.repository.NetworkDeviceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MikrotikService {

    private final MikrotikClientManager mikrotikClientManager;
    private final NetworkDeviceRepository networkDeviceRepository;
    private final PppoeAccountRepository pppoeAccountRepository;

    /**
     * Disconnect a PPPoE user by looking up their account and targeting the correct Mikrotik.
     * Called by DisconnectScheduler when a subscription expires.
     */
    public void disconnectUser(String username) {
        Optional<PppoeAccount> accountOpt = pppoeAccountRepository.findByUsername(username);
        if (accountOpt.isEmpty()) {
            log.warn("No PPPoE account found for username: {}", username);
            return;
        }

        PppoeAccount account = accountOpt.get();
        UUID routerId = account.getRouterId();

        NetworkDevice device = resolveDevice(routerId);
        if (device == null) {
            log.error("Cannot disconnect PPPoE user {} -- no reachable Mikrotik device found", username);
            return;
        }

        disconnectPppoeUser(device, username);
    }

    /**
     * Actively sever a PPPoE session on the hardware edge.
     * Uses RouterOS /ppp/active/remove to kill the live tunnel.
     */
    public void disconnectPppoeUser(NetworkDevice device, String pppoeUsername) {
        log.info("Attempting to kill PPPoE session for {} on device {} ({})",
                pppoeUsername, device.getName(), device.getVpnIp());

        try (MikrotikConnection conn = openDeviceConnection(device)) {
            List<Map<String, String>> activeSessions = conn.executeCommand(
                    "/ppp/active/print", "?name=" + pppoeUsername);

            boolean found = false;
            for (Map<String, String> session : activeSessions) {
                String id = session.get(".id");
                if (id != null) {
                    conn.executeCommand("/ppp/active/remove", "=.id=" + id);
                    found = true;
                    log.info("Severed PPPoE active session .id={} for {} on {}",
                            id, pppoeUsername, device.getName());
                }
            }

            if (!found) {
                log.info("No active PPPoE session found for {} on {} (may already be disconnected)",
                        pppoeUsername, device.getName());
            }
        } catch (Exception e) {
            log.error("Failed to disconnect PPPoE user {} on device {} ({}): {}",
                    pppoeUsername, device.getName(), device.getVpnIp(), e.getMessage());
        }
    }

    /**
     * Actively sever a Hotspot session on the hardware edge.
     * Uses RouterOS /ip/hotspot/active/remove to kill by MAC address.
     */
    public void disconnectHotspotUser(NetworkDevice device, String macAddress) {
        log.info("Attempting to kill Hotspot session for MAC {} on device {} ({})",
                macAddress, device.getName(), device.getVpnIp());

        try (MikrotikConnection conn = openDeviceConnection(device)) {
            List<Map<String, String>> activeSessions = conn.executeCommand(
                    "/ip/hotspot/active/print", "?mac-address=" + macAddress);

            boolean found = false;
            for (Map<String, String> session : activeSessions) {
                String id = session.get(".id");
                if (id != null) {
                    conn.executeCommand("/ip/hotspot/active/remove", "=.id=" + id);
                    found = true;
                    log.info("Severed Hotspot active session .id={} for MAC {} on {}",
                            id, macAddress, device.getName());
                }
            }

            if (!found) {
                log.info("No active Hotspot session found for MAC {} on {} (may already be disconnected)",
                        macAddress, device.getName());
            }
        } catch (Exception e) {
            log.error("Failed to disconnect Hotspot user {} on device {} ({}): {}",
                    macAddress, device.getName(), device.getVpnIp(), e.getMessage());
        }
    }

    /**
     * Assign user to an "EXPIRED_USERS" firewall address list.
     * This can be used with DSTNAT to redirect HTTP traffic to a payment portal.
     */
    public void assignUserToExpiredPool(NetworkDevice device, String pppoeUsername, String clientIp) {
        if (clientIp == null || clientIp.isBlank()) {
            log.debug("No client IP available for {} -- skipping expired pool assignment", pppoeUsername);
            return;
        }

        try (MikrotikConnection conn = openDeviceConnection(device)) {
            conn.executeCommand(
                    "/ip/firewall/address-list/add",
                    "=list=EXPIRED_USERS",
                    "=address=" + clientIp,
                    "=comment=expired-" + pppoeUsername
            );
            log.info("Added {} ({}) to EXPIRED_USERS address list on {}", pppoeUsername, clientIp, device.getName());
        } catch (Exception e) {
            log.warn("Failed to assign {} to expired pool on {}: {}",
                    pppoeUsername, device.getName(), e.getMessage());
        }
    }

    /**
     * Resolve a NetworkDevice by routerId. Falls back to first active Mikrotik if not found.
     */
    private NetworkDevice resolveDevice(UUID routerId) {
        if (routerId != null) {
            Optional<NetworkDevice> deviceOpt = networkDeviceRepository.findById(routerId);
            if (deviceOpt.isPresent() && Boolean.TRUE.equals(deviceOpt.get().getActive())) {
                return deviceOpt.get();
            }
            log.warn("Device {} not found or inactive -- falling back to first active Mikrotik", routerId);
        }

        return networkDeviceRepository.findByActiveTrue().stream()
                .filter(d -> "MIKROTIK".equalsIgnoreCase(d.getDeviceType()))
                .findFirst()
                .orElse(null);
    }

    private MikrotikConnection openDeviceConnection(NetworkDevice device) {
        return mikrotikClientManager.openConnection(
                device.getIpAddress(),
                device.getPort(),
                device.getUsername(),
                device.getPassword()
        );
    }
}
