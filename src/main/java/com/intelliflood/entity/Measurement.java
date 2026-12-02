package com.intelliflood.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "measurements", indexes = @Index(name = "ix_measurements_point_time", columnList = "point_id,measured_at"))
public class Measurement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "point_id", nullable = false)
    private MeasurementPoint point;

    @Column(name = "measured_at", nullable = false)
    private Instant measuredAt;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt = Instant.now();

    @Column(nullable = false, length = 16)
    private String source = "http";

    @Column(nullable = false)
    private boolean simulated = false;

    @Column(name = "distance_cm", nullable = false)
    private Double distanceCm;

    @Column(name = "readings_count", nullable = false)
    private Integer readingsCount = 1;

    @Column(name = "distance_aval_cm")
    private Double distanceAvalCm;

    @Column(name = "obstruction_distance_cm")
    private Double obstructionDistanceCm;

    @Column(name = "water_height_cm", nullable = false)
    private Double waterHeightCm;

    @Column(name = "water_level_pct", nullable = false)
    private Double waterLevelPct;

    @Column(name = "rise_rate_cm_min")
    private Double riseRateCmMin;

    @Column(name = "obstruction_pct")
    private Double obstructionPct;

    @Column(name = "obstruction_class", length = 12)
    private String obstructionClass;

    @Column(name = "blockage_detected", nullable = false)
    private boolean blockageDetected = false;

    @Column(name = "alert_level", nullable = false, length = 10)
    private String alertLevel;

    public Long getId() { return id; }
    public MeasurementPoint getPoint() { return point; }
    public void setPoint(MeasurementPoint point) { this.point = point; }
    public Instant getMeasuredAt() { return measuredAt; }
    public void setMeasuredAt(Instant measuredAt) { this.measuredAt = measuredAt; }
    public Instant getReceivedAt() { return receivedAt; }
    public void setReceivedAt(Instant receivedAt) { this.receivedAt = receivedAt; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public boolean isSimulated() { return simulated; }
    public void setSimulated(boolean simulated) { this.simulated = simulated; }
    public Double getDistanceCm() { return distanceCm; }
    public void setDistanceCm(Double distanceCm) { this.distanceCm = distanceCm; }
    public Integer getReadingsCount() { return readingsCount; }
    public void setReadingsCount(Integer readingsCount) { this.readingsCount = readingsCount; }
    public Double getDistanceAvalCm() { return distanceAvalCm; }
    public void setDistanceAvalCm(Double distanceAvalCm) { this.distanceAvalCm = distanceAvalCm; }
    public Double getObstructionDistanceCm() { return obstructionDistanceCm; }
    public void setObstructionDistanceCm(Double obstructionDistanceCm) { this.obstructionDistanceCm = obstructionDistanceCm; }
    public Double getWaterHeightCm() { return waterHeightCm; }
    public void setWaterHeightCm(Double waterHeightCm) { this.waterHeightCm = waterHeightCm; }
    public Double getWaterLevelPct() { return waterLevelPct; }
    public void setWaterLevelPct(Double waterLevelPct) { this.waterLevelPct = waterLevelPct; }
    public Double getRiseRateCmMin() { return riseRateCmMin; }
    public void setRiseRateCmMin(Double riseRateCmMin) { this.riseRateCmMin = riseRateCmMin; }
    public Double getObstructionPct() { return obstructionPct; }
    public void setObstructionPct(Double obstructionPct) { this.obstructionPct = obstructionPct; }
    public String getObstructionClass() { return obstructionClass; }
    public void setObstructionClass(String obstructionClass) { this.obstructionClass = obstructionClass; }
    public boolean isBlockageDetected() { return blockageDetected; }
    public void setBlockageDetected(boolean blockageDetected) { this.blockageDetected = blockageDetected; }
    public String getAlertLevel() { return alertLevel; }
    public void setAlertLevel(String alertLevel) { this.alertLevel = alertLevel; }
}
