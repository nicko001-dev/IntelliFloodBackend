package com.intelliflood.transformer;

import com.intelliflood.config.IntelliFloodProperties;
import com.intelliflood.dto.PointCreated;
import com.intelliflood.dto.PointOut;
import com.intelliflood.dto.PointUpdate;
import com.intelliflood.dto.PointCreate;
import com.intelliflood.entity.MeasurementPoint;
import com.intelliflood.entity.Zone;
import com.intelliflood.enums.AlertLevel;
import com.intelliflood.enums.Connectivity;
import org.mapstruct.*;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.time.Instant;

@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR,
        uses = ZoneTransformer.class,
        imports = AlertLevel.class
)
public abstract class PointTransformer {

    @Autowired
    protected IntelliFloodProperties props;

    public String computeConnectivity(MeasurementPoint p) {
        if (p.getLastSeenAt() == null) return Connectivity.UNKNOWN.getValue();
        long seconds = Duration.between(p.getLastSeenAt(), Instant.now()).getSeconds();
        return (seconds <= props.getSensorOfflineAfterSeconds() ? Connectivity.ONLINE : Connectivity.OFFLINE).getValue();
    }

    @Mapping(target = "levelColor", expression = "java(AlertLevel.fromValue(p.getCurrentLevel()).getColor())")
    @Mapping(target = "connectivity", expression = "java(computeConnectivity(p))")
    public abstract PointOut toOut(MeasurementPoint p);

    @Mapping(target = "id", source = "p.id")
    @Mapping(target = "levelColor", expression = "java(AlertLevel.fromValue(p.getCurrentLevel()).getColor())")
    @Mapping(target = "connectivity", expression = "java(computeConnectivity(p))")
    @Mapping(target = "apiKey", source = "rawApiKey")
    public abstract PointCreated toCreated(MeasurementPoint p, String rawApiKey);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "name", source = "dto.name")
    @Mapping(target = "latitude", source = "dto.latitude")
    @Mapping(target = "longitude", source = "dto.longitude")
    @Mapping(target = "zone", source = "zone")
    @Mapping(target = "apiKeyHash", source = "apiKeyHash")
    @Mapping(target = "active", source = "dto.active", defaultValue = "true")
    @Mapping(target = "simulated", source = "dto.simulated", defaultValue = "false")
    @Mapping(target = "orangePct", source = "dto.orangePct", defaultValue = "50.0")
    @Mapping(target = "redPct", source = "dto.redPct", defaultValue = "80.0")
    @Mapping(target = "fastRiseCmMin", source = "dto.fastRiseCmMin", defaultValue = "2.0")
    @Mapping(target = "fastRiseMinPct", source = "dto.fastRiseMinPct", defaultValue = "10.0")
    @Mapping(target = "obstructionPartialPct", source = "dto.obstructionPartialPct", defaultValue = "20.0")
    @Mapping(target = "obstructionStrongPct", source = "dto.obstructionStrongPct", defaultValue = "50.0")
    @Mapping(target = "obstructionCriticalPct", source = "dto.obstructionCriticalPct", defaultValue = "80.0")
    @Mapping(target = "blockageDeltaCm", source = "dto.blockageDeltaCm", defaultValue = "10.0")
    @Mapping(target = "obstructionFromLevelSensor", source = "dto.obstructionFromLevelSensor", defaultValue = "false")
    @Mapping(target = "currentLevel", ignore = true)
    @Mapping(target = "waterHeightCm", ignore = true)
    @Mapping(target = "waterLevelPct", ignore = true)
    @Mapping(target = "riseRateCmMin", ignore = true)
    @Mapping(target = "obstructionPct", ignore = true)
    @Mapping(target = "obstructionClass", ignore = true)
    @Mapping(target = "blockageDetected", ignore = true)
    @Mapping(target = "lastSeenAt", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    public abstract MeasurementPoint toEntity(PointCreate dto, Zone zone, String apiKeyHash);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "zone", ignore = true)
    @Mapping(target = "apiKeyHash", ignore = true)
    @Mapping(target = "currentLevel", ignore = true)
    @Mapping(target = "waterHeightCm", ignore = true)
    @Mapping(target = "waterLevelPct", ignore = true)
    @Mapping(target = "riseRateCmMin", ignore = true)
    @Mapping(target = "obstructionPct", ignore = true)
    @Mapping(target = "obstructionClass", ignore = true)
    @Mapping(target = "blockageDetected", ignore = true)
    @Mapping(target = "lastSeenAt", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    public abstract void updateEntity(PointUpdate dto, @MappingTarget MeasurementPoint entity);
}
