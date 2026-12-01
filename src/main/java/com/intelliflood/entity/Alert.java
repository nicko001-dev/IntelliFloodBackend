package com.intelliflood.entity;

import com.intelliflood.enums.AlertStatus;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "alerts")
public class Alert {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "point_id", nullable = false)
    private MeasurementPoint point;

    @Column(name = "measurement_id")
    private Long measurementId;

    @Column(nullable = false, length = 10)
    private String level;

    @Column(nullable = false, length = 10)
    private String status = AlertStatus.OPEN.getValue();

    @Column(nullable = false, columnDefinition = "TEXT")
    private String reason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "resolved_at")
    private Instant resolvedAt;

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

    @Column(name = "message_residents", nullable = false, columnDefinition = "TEXT")
    private String messageResidents = "";

    @Column(name = "message_onpc", nullable = false, columnDefinition = "TEXT")
    private String messageOnpc = "";

    @Column(name = "message_source", nullable = false, length = 12)
    private String messageSource = "fallback";

    @Column(name = "ai_error", columnDefinition = "TEXT")
    private String aiError;

    @Column(name = "measurement_received_at")
    private Instant measurementReceivedAt;

    @Column(name = "notified_at")
    private Instant notifiedAt;

    @Column(name = "latency_ms")
    private Integer latencyMs;

    public Long getId() { return id; }
    public MeasurementPoint getPoint() { return point; }
    public void setPoint(MeasurementPoint point) { this.point = point; }
    public Long getMeasurementId() { return measurementId; }
    public void setMeasurementId(Long measurementId) { this.measurementId = measurementId; }
    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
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
    public String getMessageResidents() { return messageResidents; }
    public void setMessageResidents(String messageResidents) { this.messageResidents = messageResidents; }
    public String getMessageOnpc() { return messageOnpc; }
    public void setMessageOnpc(String messageOnpc) { this.messageOnpc = messageOnpc; }
    public String getMessageSource() { return messageSource; }
    public void setMessageSource(String messageSource) { this.messageSource = messageSource; }
    public String getAiError() { return aiError; }
    public void setAiError(String aiError) { this.aiError = aiError; }
    public Instant getMeasurementReceivedAt() { return measurementReceivedAt; }
    public void setMeasurementReceivedAt(Instant measurementReceivedAt) { this.measurementReceivedAt = measurementReceivedAt; }
    public Instant getNotifiedAt() { return notifiedAt; }
    public void setNotifiedAt(Instant notifiedAt) { this.notifiedAt = notifiedAt; }
    public Integer getLatencyMs() { return latencyMs; }
    public void setLatencyMs(Integer latencyMs) { this.latencyMs = latencyMs; }
}
