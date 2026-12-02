package com.intelliflood.repository;

import com.intelliflood.entity.Measurement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;

public interface MeasurementRepository extends JpaRepository<Measurement, Long> {
    @Query("SELECT m FROM Measurement m WHERE m.point.id = :pointId AND m.measuredAt >= :from AND m.measuredAt < :to ORDER BY m.measuredAt ASC")
    List<Measurement> findWindow(@Param("pointId") Long pointId, @Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT m FROM Measurement m WHERE m.point.id = :pointId AND (:since IS NULL OR m.measuredAt >= :since) AND (:until IS NULL OR m.measuredAt <= :until) ORDER BY m.measuredAt DESC")
    Page<Measurement> findHistory(@Param("pointId") Long pointId, @Param("since") Instant since, @Param("until") Instant until, Pageable pageable);

    @Query("SELECT m.distanceCm FROM Measurement m WHERE m.point.id = :pointId ORDER BY m.measuredAt DESC")
    List<Double> findLatestDistances(@Param("pointId") Long pointId, Pageable pageable);
}
