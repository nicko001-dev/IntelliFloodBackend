package com.intelliflood.service;

import com.intelliflood.dto.*;
import com.intelliflood.entity.Measurement;
import com.intelliflood.entity.MeasurementPoint;
import com.intelliflood.enums.AlertStatus;
import com.intelliflood.exception.AppException;
import com.intelliflood.exception.InternalErrorException;
import com.intelliflood.exception.NotFoundException;
import com.intelliflood.repository.AlertRepository;
import com.intelliflood.repository.MeasurementPointRepository;
import com.intelliflood.repository.MeasurementRepository;
import com.intelliflood.repository.ZoneRepository;
import com.intelliflood.transformer.AlertTransformer;
import com.intelliflood.transformer.MeasurementTransformer;
import com.intelliflood.transformer.PointTransformer;
import com.intelliflood.transformer.ZoneTransformer;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class PublicQueryService {

    private final ZoneRepository zoneRepo;
    private final MeasurementPointRepository pointRepo;
    private final MeasurementRepository measurementRepo;
    private final AlertRepository alertRepo;
    private final ZoneTransformer zoneTransformer;
    private final PointTransformer pointTransformer;
    private final MeasurementTransformer measurementTransformer;
    private final AlertTransformer alertTransformer;

    public PublicQueryService(
            ZoneRepository zoneRepo,
            MeasurementPointRepository pointRepo,
            MeasurementRepository measurementRepo,
            AlertRepository alertRepo,
            ZoneTransformer zoneTransformer,
            PointTransformer pointTransformer,
            MeasurementTransformer measurementTransformer,
            AlertTransformer alertTransformer
    ) {
        this.zoneRepo = zoneRepo;
        this.pointRepo = pointRepo;
        this.measurementRepo = measurementRepo;
        this.alertRepo = alertRepo;
        this.zoneTransformer = zoneTransformer;
        this.pointTransformer = pointTransformer;
        this.measurementTransformer = measurementTransformer;
        this.alertTransformer = alertTransformer;
    }

    public PageResponse<ZoneOut> listZones(int page, int size) {
        try {
            return PageResponse.from(zoneRepo.findAllByOrderByCommuneAscNameAsc(PageRequest.of(page, size)).map(zoneTransformer::toOut));
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la récupération des zones", ex);
        }
    }

    public ZoneOut getZone(Long zoneId) {
        try {
            return zoneRepo.findById(zoneId).map(zoneTransformer::toOut)
                    .orElseThrow(() -> new NotFoundException("Zone introuvable"));
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la récupération de la zone", ex);
        }
    }

    public PageResponse<PointOut> listPoints(Long zoneId, String level, int page, int size) {
        try {
            return PageResponse.from(pointRepo.findActivePaged(zoneId, level, PageRequest.of(page, size)).map(pointTransformer::toOut));
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la récupération des points", ex);
        }
    }

    public Map<String, Object> pointsGeojson(Long zoneId) {
        try {
            List<Map<String, Object>> features = pointRepo.findAllActiveWithZone().stream()
                    .filter(p -> zoneId == null || p.getZone().getId().equals(zoneId))
                    .map(p -> {
                        PointOut out = pointTransformer.toOut(p);
                        Map<String, Object> props = new LinkedHashMap<>();
                        props.put("id", out.id());
                        props.put("code", out.code());
                        props.put("name", out.name());
                        props.put("zone", out.zone().name());
                        props.put("commune", out.zone().commune());
                        props.put("level", out.currentLevel());
                        props.put("color", out.levelColor());
                        props.put("water_level_pct", out.waterLevelPct());
                        props.put("obstruction_class", out.obstructionClass());
                        props.put("connectivity", out.connectivity());
                        props.put("last_seen_at", out.lastSeenAt() != null ? out.lastSeenAt().toString() : null);

                        return Map.<String, Object>of(
                                "type", "Feature",
                                "geometry", Map.of("type", "Point", "coordinates", List.of(p.getLongitude(), p.getLatitude())),
                                "properties", props
                        );
                    })
                    .toList();
            return Map.of("type", "FeatureCollection", "features", features);
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la génération du GeoJSON", ex);
        }
    }

    public PointOut getPoint(Long pointId) {
        try {
            return pointRepo.findByIdWithZone(pointId).map(pointTransformer::toOut)
                    .orElseThrow(() -> new NotFoundException("Point de mesure introuvable"));
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la récupération du point", ex);
        }
    }

    public PageResponse<MeasurementOut> pointMeasurements(Long pointId, Instant since, Instant until, int page, int size) {
        try {
            if (!pointRepo.existsById(pointId)) throw new NotFoundException("Point de mesure introuvable");
            return PageResponse.from(measurementRepo.findHistory(pointId, since, until, PageRequest.of(page, size))
                    .map(measurementTransformer::toOut));
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la récupération des mesures", ex);
        }
    }

    public List<HistoryBucket> pointHistory(Long pointId, int hours, int bucketMinutes) {
        try {
            if (!pointRepo.existsById(pointId)) throw new NotFoundException("Point de mesure introuvable");
            Instant now = Instant.now();
            Instant start = now.minus(hours, ChronoUnit.HOURS);
            List<Measurement> rows = measurementRepo.findWindow(pointId, start, now.plusSeconds(1));
            long size = bucketMinutes * 60L;
            Map<Long, List<Measurement>> buckets = new TreeMap<>();
            for (Measurement m : rows) {
                long key = m.getMeasuredAt().getEpochSecond() / size;
                buckets.computeIfAbsent(key, k -> new ArrayList<>()).add(m);
            }
            List<HistoryBucket> out = new ArrayList<>();
            for (var entry : buckets.entrySet()) {
                List<Measurement> items = entry.getValue();
                double avgH = items.stream().mapToDouble(Measurement::getWaterHeightCm).average().orElse(0);
                double maxH = items.stream().mapToDouble(Measurement::getWaterHeightCm).max().orElse(0);
                double avgPct = items.stream().mapToDouble(Measurement::getWaterLevelPct).average().orElse(0);
                double maxPct = items.stream().mapToDouble(Measurement::getWaterLevelPct).max().orElse(0);
                Double maxObs = items.stream().map(Measurement::getObstructionPct).filter(Objects::nonNull)
                        .max(Double::compareTo).orElse(null);
                Double maxRise = items.stream().map(Measurement::getRiseRateCmMin).filter(Objects::nonNull)
                        .max(Double::compareTo).orElse(null);
                out.add(new HistoryBucket(
                        Instant.ofEpochSecond(entry.getKey() * size),
                        Math.round(avgH * 100.0) / 100.0,
                        maxH,
                        Math.round(avgPct * 10.0) / 10.0,
                        maxPct,
                        maxObs,
                        maxRise,
                        items.size()
                ));
            }
            return out;
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors du calcul de l'historique", ex);
        }
    }

    public PageResponse<AlertOut> listAlerts(String status, String level, Long zoneId, Long pointId, int page, int size) {
        try {
            return PageResponse.from(alertRepo.search(status, level, zoneId, pointId, PageRequest.of(page, size))
                    .map(alertTransformer::toOut));
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la récupération des alertes", ex);
        }
    }

    public AlertOut getAlert(Long alertId) {
        try {
            return alertRepo.findByIdWithPointAndZone(alertId).map(alertTransformer::toOut)
                    .orElseThrow(() -> new NotFoundException("Alerte introuvable"));
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la récupération de l'alerte", ex);
        }
    }

    public Map<String, Object> summary() {
        try {
            List<MeasurementPoint> active = pointRepo.findAllActiveWithZone();
            long rouge = active.stream().filter(p -> "rouge".equals(p.getCurrentLevel())).count();
            long orange = active.stream().filter(p -> "orange".equals(p.getCurrentLevel())).count();
            long vert = active.stream().filter(p -> "vert".equals(p.getCurrentLevel())).count();
            long openAlerts = alertRepo.countByStatus(AlertStatus.OPEN.getValue());
            return Map.of("rouge", rouge, "orange", orange, "vert", vert, "open_alerts", openAlerts);
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors du calcul du résumé", ex);
        }
    }
}
