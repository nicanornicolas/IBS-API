package com.ikonex.ibs_api.networkdevice.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

@Getter
@Setter
@Entity
@Table(name = "network_device")
public class NetworkDevice {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "ip_address", nullable = false, length = 100)
    private String ipAddress;

    @Column
    private Integer port;

    
    @Column(name = "device_type", length = 20)
    private String deviceType; 

    @Column(length = 100)
    private String username;

    @Column(columnDefinition = "TEXT")
    private String password;

   
    @Column(name = "snmp_community", length = 100)
    private String snmpCommunity;

    @Column(name = "snmp_version", length = 10)
    private String snmpVersion;

   
    @Column(length = 100)
    private String site;

    @Column(length = 100)
    private String region;

    @Column(length = 100)
    private String location;

  
    @Column(nullable = false)
    private Boolean active = true;

    @Column(nullable = false)
    private Boolean online = false;

  
    @Column(name = "last_checked_at")
    private LocalDateTime lastCheckedAt;

    @Column(name = "last_seen_at")
    private LocalDateTime lastSeenAt;

   
    @Column(name = "cpu_load", length = 10)
    private String cpuLoad;

    @Column(length = 50)
    private String uptime;

  
    @Column(name = "max_sessions")
    private Integer maxSessions;

    @Column(name = "current_sessions")
    private Integer currentSessions;

  
    @Column(columnDefinition = "TEXT")
    private String description;

   
    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "vpn_ip", length = 50)
    private String vpnIp;

    @Column(name = "wireguard_public_key", length = 100, unique = true)
    private String wireguardPublicKey;

    @Column(name = "wireguard_status", length = 20)
    private String wireguardStatus;

   
    @Column(name = "hotspot_subnet", length = 20)
    private String hotspotSubnet;
    
    @Column(name = "jsonrecord", columnDefinition = "TEXT")
    private String jsonrecord;

    private LocalDateTime lastStatusUpdate;


}