package com.intelliflood.repository;

import com.intelliflood.entity.MeasurementPoint;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface MeasurementPointRepository extends JpaRepository<MeasurementPoint, Long> {
    Optional<MeasurementPoint> findByCode(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM MeasurementPoint p JOIN FETCH p.zone WHERE p.code = :code")
    Optional<MeasurementPoint> findByCodeForUpdate(@Param("code") String code);

    @Query("SELECT p FROM MeasurementPoint p JOIN FETCH p.zone WHERE p.id = :id")
    Optional<MeasurementPoint> findByIdWithZone(@Param("id") Long id);

    @Query("SELECT p FROM MeasurementPoint p JOIN FETCH p.zone WHERE p.active = true ORDER BY p.name ASC")
    List<MeasurementPoint> findAllActiveWithZone();

    @Query(
            value = "SELECT p FROM MeasurementPoint p JOIN FETCH p.zone WHERE p.active = true AND (:zoneId IS NULL OR p.zone.id = :zoneId) AND (:level IS NULL OR p.currentLevel = :level) ORDER BY p.name ASC",
            countQuery = "SELECT COUNT(p) FROM MeasurementPoint p WHERE p.active = true AND (:zoneId IS NULL OR p.zone.id = :zoneId) AND (:level IS NULL OR p.currentLevel = :level)"
    )
    Page<MeasurementPoint> findActivePaged(@Param("zoneId") Long zoneId, @Param("level") String level, Pageable pageable);

    boolean existsByCode(String code);
}
