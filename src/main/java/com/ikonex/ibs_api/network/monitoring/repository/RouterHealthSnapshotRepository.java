package com.ikonex.ibs_api.network.monitoring.repository;

import com.ikonex.ibs_api.network.monitoring.entity.RouterHealthSnapshot;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RouterHealthSnapshotRepository extends JpaRepository<RouterHealthSnapshot, Long> {

    List<RouterHealthSnapshot> findByRouterIdOrderByCreatedAtDesc(Long routerId, Pageable pageable);

    @Query(value = "SELECT * FROM router_health_snapshots WHERE router_id = :routerId ORDER BY created_at DESC LIMIT 1", nativeQuery = true)
    RouterHealthSnapshot findLatestByRouterId(@Param("routerId") Long routerId);
}
