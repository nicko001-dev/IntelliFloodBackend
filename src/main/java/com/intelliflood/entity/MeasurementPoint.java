package com.intelliflood.entity;

import com.intelliflood.enums.AlertLevel;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "measurement_points")
public class MeasurementPoint {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "zone_id", nullable = false)
    private Zone zone;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private boolean simulated = false;

    @Column(name = "api_key_hash", length = 64)
    private String apiKeyHash;

    @Column(name = "canal_depth_cm", nullable = false)
    private Double canalDepthCm;

    @Column(name = "sensor_height_cm", nullable = false)
    private Double sensorHeightCm;

    @Column(name = "d0_cm")
    private Double d0Cm;

    @Column(name = "orange_pct", nullable = false)
    private Double orangePct = 50.0;

    @Column(name = "red_pct", nullable = false)
    private Double redPct = 80.0;

    @Column(name = "fast_rise_cm_min", nullable = false)
    private Double fastRiseCmMin = 2.0;

    @Column(name = "fast_rise_min_pct", nullable = false)
    private Double fastRiseMinPct = 10.0;

    @Column(name = "obstruction_partial_pct", nullable = false)
    private Double obstructionPartialPct = 20.0;

    @Column(name = "obstruction_strong_pct", nullable = false)
    private Double obstructionStrongPct = 50.0;

    @Column(name = "obstruction_critical_pct", nullable = false)
    private Double obstructionCriticalPct = 80.0;

    @Column(name = "blockage_delta_cm", nullable = false)
    private Double blockageDeltaCm = 10.0;

    @Column(name = "obstruction_from_level_sensor", nullable = false)
    private boolean obstructionFromLevelSensor = false;

    @Column(name = "current_level", nullable = false, length = 10)
    private String currentLevel = AlertLevel.VERT.getValue();

    @Column(name = "water_height_cm")
    private Double waterHeightCm;

    @Column(name = "water_level_pct")
    private Double waterLevelPct;

    @Column(name = "rise_rate_cm_min")
    private Double riseRateCmMin;

    @Column(name = "obstruction_pct")
    private Double obstructionPct;

    @Column(name = "obstruction_class", length = 12)
    private String obstructionClass;

    @Column(name = "blockage_detected", nullable = false)
    private boolean blockageDetected = false;

    @Column(name = "last_seen_at")
    private Instant lastSeenAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Zone getZone() { return zone; }
    public void setZone(Zone zone) { this.zone = zone; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public boolean isSimulated() { return simulated; }
    public void setSimulated(boolean simulated) { this.simulated = simulated; }
    public String getApiKeyHash() { return apiKeyHash; }
    public void setApiKeyHash(String apiKeyHash) { this.apiKeyHash = apiKeyHash; }
    public Double getCanalDepthCm() { return canalDepthCm; }
    public void setCanalDepthCm(Double canalDepthCm) { this.canalDepthCm = canalDepthCm; }
    public Double getSensorHeightCm() { return sensorHeightCm; }
    public void setSensorHeightCm(Double sensorHeightCm) { this.sensorHeightCm = sensorHeightCm; }
    public Double getD0Cm() { return d0Cm; }
    public void setD0Cm(Double d0Cm) { this.d0Cm = d0Cm; }
    public Double getOrangePct() { return orangePct; }
    public void setOrangePct(Double orangePct) { this.orangePct = orangePct; }
    public Double getRedPct() { return redPct; }
    public void setRedPct(Double redPct) { this.redPct = redPct; }
    public Double getFastRiseCmMin() { return fastRiseCmMin; }
    public void setFastRiseCmMin(Double fastRiseCmMin) { this.fastRiseCmMin = fastRiseCmMin; }
    public Double getFastRiseMinPct() { return fastRiseMinPct; }
    public void setFastRiseMinPct(Double fastRiseMinPct) { this.fastRiseMinPct = fastRiseMinPct; }
    public Double getObstructionPartialPct() { return obstructionPartialPct; }
    public void setObstructionPartialPct(Double v) { this.obstructionPartialPct = v; }
    public Double getObstructionStrongPct() { return obstructionStrongPct; }
    public void setObstructionStrongPct(Double v) { this.obstructionStrongPct = v; }
    public Double getObstructionCriticalPct() { return obstructionCriticalPct; }
    public void setObstructionCriticalPct(Double v) { this.obstructionCriticalPct = v; }
    public Double getBlockageDeltaCm() { return blockageDeltaCm; }
    public void setBlockageDeltaCm(Double blockageDeltaCm) { this.blockageDeltaCm = blockageDeltaCm; }
    public boolean isObstructionFromLevelSensor() { return obstructionFromLevelSensor; }
    public void setObstructionFromLevelSensor(boolean v) { this.obstructionFromLevelSensor = v; }
    public String getCurrentLevel() { return currentLevel; }
    public void setCurrentLevel(String currentLevel) { this.currentLevel = currentLevel; }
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
    public Instant getLastSeenAt() { return lastSeenAt; }
    public void setLastSeenAt(Instant lastSeenAt) { this.lastSeenAt = lastSeenAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
