package com.ikonex.ibs_api.networkdevice.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Component
public class TunnelIpAllocator {

    private static final Logger log = LoggerFactory.getLogger(TunnelIpAllocator.class);
    private static final int MAX_LAST_OCTET = 254;

    @Value("${wireguard.tunnel.base-ip:10.8.0}")
    private String baseTunnelIp;

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public String assignNextTunnelIp() {
        Long nextOctet = (Long) entityManager.createNativeQuery("SELECT nextval('tunnel_ip_seq')")
                .getSingleResult();

        if (nextOctet > MAX_LAST_OCTET) {
            log.error("Tunnel IP pool exhausted. Next octet: {}", nextOctet);
            throw new IllegalStateException("No available tunnel IPs. Maximum limit of " + MAX_LAST_OCTET + " reached.");
        }

        String tunnelIp = baseTunnelIp + "." + nextOctet;
        log.info("Assigned tunnel IP: {} (sequence octet: {})", tunnelIp, nextOctet);
        return tunnelIp;
    }
}
