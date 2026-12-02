package com.intelliflood.repository;

import com.intelliflood.entity.Alert;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AlertRepository extends JpaRepository<Alert, Long> {
    List<Alert> findByPointIdAndStatus(Long pointId, String status);

    Optional<Alert> findTopByPointIdAndLevelAndCreatedAtGreaterThanEqualOrderByCreatedAtDesc(Long pointId, String level, Instant since);

    @Query("SELECT a FROM Alert a JOIN FETCH a.point p JOIN FETCH p.zone WHERE a.id = :id")
    Optional<Alert> findByIdWithPointAndZone(@Param("id") Long id);

    @Query("SELECT a FROM Alert a JOIN FETCH a.point p JOIN FETCH p.zone WHERE a.status = 'open' ORDER BY a.createdAt DESC")
    List<Alert> findOpenWithPointAndZone();

    @Query(
            value = "SELECT a FROM Alert a JOIN FETCH a.point p JOIN FETCH p.zone WHERE (:status IS NULL OR a.status = :status) AND (:level IS NULL OR a.level = :level) AND (:pointId IS NULL OR p.id = :pointId) AND (:zoneId IS NULL OR p.zone.id = :zoneId) ORDER BY a.createdAt DESC",
            countQuery = "SELECT COUNT(a) FROM Alert a JOIN a.point p WHERE (:status IS NULL OR a.status = :status) AND (:level IS NULL OR a.level = :level) AND (:pointId IS NULL OR p.id = :pointId) AND (:zoneId IS NULL OR p.zone.id = :zoneId)"
    )
    Page<Alert> search(@Param("status") String status, @Param("level") String level, @Param("zoneId") Long zoneId, @Param("pointId") Long pointId, Pageable pageable);

    long countByStatus(String status);

    @Query("SELECT a FROM Alert a WHERE a.latencyMs IS NOT NULL ORDER BY a.createdAt DESC")
    List<Alert> findRecentWithLatency(Pageable pageable);
}
