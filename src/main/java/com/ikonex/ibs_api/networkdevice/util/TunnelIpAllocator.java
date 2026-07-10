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

    private static final int RESERVED_INFRA_OFFSET = 256;
    private static final long MAX_POOL_SEQ = 65534;

    @Value("${wireguard.tunnel.base-subnet:10.8}")
    private String baseSubnet;

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public String assignNextTunnelIp() {
        Long seq = (Long) entityManager.createNativeQuery("SELECT nextval('tunnel_ip_seq')")
                .getSingleResult();

        if (seq > MAX_POOL_SEQ) {
            log.error("Tunnel IP pool exhausted. Sequence value: {}", seq);
            throw new IllegalStateException("No available tunnel IPs. Maximum pool size of " + MAX_POOL_SEQ + " reached.");
        }

        long adjusted = seq + RESERVED_INFRA_OFFSET;

        int thirdOctet = (int) ((adjusted / 256) % 256);
        int fourthOctet = (int) (adjusted % 256);

        String tunnelIp = baseSubnet + "." + thirdOctet + "." + fourthOctet;
        log.info("Allocated tunnel IP: {}/32 (sequence: {})", tunnelIp, seq);
        return tunnelIp;
    }
}
