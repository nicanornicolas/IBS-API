package com.ikonex.ibs_api.networkdevice.service;

import com.ikonex.ibs_api.networkdevice.client.MikrotikClientManager;
import com.ikonex.ibs_api.networkdevice.client.MikrotikConnection;
import com.ikonex.ibs_api.networkdevice.entity.NetworkDevice;
import com.ikonex.ibs_api.networkdevice.entity.HotspotSession;
import com.ikonex.ibs_api.networkdevice.repository.HotspotSessionRepository;
import com.ikonex.ibs_api.networkdevice.repository.NetworkDeviceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class HotspotService {

    private final MikrotikClientManager mikrotikClientManager;
    private final HotspotSessionRepository hotspotSessionRepository;
    private final NetworkDeviceRepository networkDeviceRepository;

    /**
     * Terminate all expired hotspot sessions across all active Mikrotik devices.
     * Called by SessionExpiryScheduler.
     */
    @Transactional
    public void terminateExpiredSessions() {
        List<HotspotSession> expiredSessions = hotspotSessionRepository
                .findSessionsExpiringSoon(LocalDateTime.now());

        if (expiredSessions.isEmpty()) {
            return;
        }

        log.info("[HotspotService] Found {} expired hotspot sessions to terminate", expiredSessions.size());

        for (HotspotSession session : expiredSessions) {
            NetworkDevice device = session.getDevice();
            if (device == null || !Boolean.TRUE.equals(device.getActive())) {
                log.warn("[HotspotService] Skipping session {} — device unavailable", session.getId());
                markSessionExpired(session);
                continue;
            }

            try {
                terminateSessionOnHardware(device, session.getMacAddress());
                log.info("[HotspotService] Terminated hotspot session for MAC {} on device {}",
                        session.getMacAddress(), device.getName());
            } catch (Exception e) {
                log.error("[HotspotService] Failed to terminate session for MAC {} on {}: {}",
                        session.getMacAddress(), device.getName(), e.getMessage());
            }

            markSessionExpired(session);
        }
    }

    /**
     * Terminate a specific hotspot session by MAC on a given device.
     */
    public void disconnectByMac(NetworkDevice device, String macAddress) {
        log.info("[HotspotService] Disconnecting MAC {} on device {} ({})",
                macAddress, device.getName(), device.getVpnIp());

        try (MikrotikConnection conn = openDeviceConnection(device)) {
            removeActiveHotspotSession(conn, macAddress);
        } catch (Exception e) {
            log.error("[HotspotService] Failed to disconnect MAC {} on {}: {}",
                    macAddress, device.getName(), e.getMessage());
        }
    }

    private void terminateSessionOnHardware(NetworkDevice device, String macAddress) {
        try (MikrotikConnection conn = openDeviceConnection(device)) {
            removeActiveHotspotSession(conn, macAddress);
        } catch (Exception e) {
            log.error("[HotspotService] Hardware disconnect failed for MAC {} on {}: {}",
                    macAddress, device.getName(), e.getMessage());
        }
    }

    private void removeActiveHotspotSession(MikrotikConnection conn, String macAddress) throws Exception {
        List<Map<String, String>> activeSessions = conn.executeCommand(
                "/ip/hotspot/active/print", "?mac-address=" + macAddress);

        for (Map<String, String> session : activeSessions) {
            String id = session.get(".id");
            if (id != null) {
                conn.executeCommand("/ip/hotspot/active/remove", "=.id=" + id);
                log.info("[HotspotService] Removed active hotspot session .id={} for MAC {}", id, macAddress);
            }
        }
    }

    private void markSessionExpired(HotspotSession session) {
        session.setSessionStatus("EXPIRED");
        session.setEndedAt(LocalDateTime.now());
        hotspotSessionRepository.save(session);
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
