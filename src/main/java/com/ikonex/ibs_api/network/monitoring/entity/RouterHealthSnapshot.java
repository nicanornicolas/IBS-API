package com.ikonex.ibs_api.network.monitoring.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.UUID;

@Entity
@Table(name = "router_health_snapshots")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RouterHealthSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idxno")
    private Long idxno;

    @NotNull
    @Column(name = "router_id", nullable = false)
    private Long routerId;

    @NotNull
    @Column(name = "cpu_usage", nullable = false)
    private Integer cpuUsage;

    @NotNull
    @Column(name = "total_memory", nullable = false)
    private Long totalMemory;

    @NotNull
    @Column(name = "free_memory", nullable = false)
    private Long freeMemory;

    @Column(name = "temperature", precision = 5, scale = 2)
    private BigDecimal temperature;

    @Column(name = "active_pppoe_sessions")
    private Integer activePppoeSessions;

    @Column(name = "active_hotspot_sessions")
    private Integer activeHotspotSessions;

    @NotNull
    @Column(name = "uptime", nullable = false, length = 50)
    private String uptime;

    @Column(name = "latency_ms")
    private Integer latencyMs;

    @Column(name = "created_at", updatable = false)
    private ZonedDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = ZonedDateTime.now();
    }
}
