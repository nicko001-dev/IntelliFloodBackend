package com.intelliflood.service;

import com.intelliflood.config.IntelliFloodProperties;
import com.intelliflood.dto.BatchIngestOut;
import com.intelliflood.dto.IngestOut;
import com.intelliflood.dto.MeasurementBatchIn;
import com.intelliflood.dto.MeasurementIn;
import com.intelliflood.entity.Alert;
import com.intelliflood.entity.Measurement;
import com.intelliflood.entity.MeasurementPoint;
import com.intelliflood.exception.*;
import com.intelliflood.repository.MeasurementPointRepository;
import com.intelliflood.repository.MeasurementRepository;
import com.intelliflood.security.ApiKeyService;
import com.intelliflood.transformer.MeasurementTransformer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class IngestionService {

    private static final Duration MAX_FUTURE_SKEW = Duration.ofMinutes(5);
    private static final Duration MAX_PAST_AGE = Duration.ofDays(7);

    private final MeasurementPointRepository pointRepo;
    private final MeasurementRepository measurementRepo;
    private final AnalysisService analysis;
    private final AlertingService alerting;
    private final DispatchService dispatch;
    private final RealtimeWebSocketHandler wsHandler;
    private final MeasurementTransformer measurementTransformer;
    private final ApiKeyService apiKeyService;
    private final IntelliFloodProperties props;

    public IngestionService(
            MeasurementPointRepository pointRepo,
            MeasurementRepository measurementRepo,
            AnalysisService analysis,
            AlertingService alerting,
            DispatchService dispatch,
            RealtimeWebSocketHandler wsHandler,
            MeasurementTransformer measurementTransformer,
            ApiKeyService apiKeyService,
            IntelliFloodProperties props
    ) {
        this.pointRepo = pointRepo;
        this.measurementRepo = measurementRepo;
        this.analysis = analysis;
        this.alerting = alerting;
        this.dispatch = dispatch;
        this.wsHandler = wsHandler;
        this.measurementTransformer = measurementTransformer;
        this.apiKeyService = apiKeyService;
        this.props = props;
    }

    @Transactional
    public IngestOut ingestHttp(MeasurementIn payload, String apiKey) {
        try {
            MeasurementPoint point = authenticatePoint(payload.pointCode(), apiKey);
            return ingestOne(point, payload, "http");
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de l'ingestion de la mesure", ex);
        }
    }

    @Transactional
    public BatchIngestOut ingestBatchHttp(MeasurementBatchIn payload, String apiKey) {
        try {
            MeasurementPoint point = authenticatePoint(payload.pointCode(), apiKey);
            List<MeasurementIn> ordered = payload.measurements().stream()
                    .peek(m -> {
                        if (m.measuredAt() == null) {
                            throw new BadRequestException("measured_at est requis pour chaque mesure d'un lot");
                        }
                    })
                    .sorted(Comparator.comparing(MeasurementIn::measuredAt))
                    .toList();
            List<IngestOut> results = new ArrayList<>();
            for (MeasurementIn reading : ordered) {
                results.add(ingestOne(point, reading, "http"));
            }
            return new BatchIngestOut(results.size(), results);
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de l'ingestion du lot de mesures", ex);
        }
    }

    @Transactional
    public void ingestMqtt(String code, MeasurementIn reading, String apiKey) {
        MeasurementPoint point = authenticatePoint(code, apiKey);
        ingestOne(point, reading, "mqtt");
    }

    private MeasurementPoint authenticatePoint(String code, String apiKey) {
        var opt = pointRepo.findByCodeForUpdate(code);
        if (opt.isEmpty()) {
            if (apiKeyService.isGlobalSensorKeyValid(apiKey)) {
                throw new NotFoundException("Point de mesure inconnu");
            }
            throw new UnauthorizedException("Clé d'API invalide ou absente (X-API-Key)");
        }
        MeasurementPoint point = opt.get();
        if (!apiKeyService.isSensorKeyValid(point, apiKey)) {
            throw new UnauthorizedException("Clé d'API invalide ou absente (X-API-Key)");
        }
        if (!point.isActive()) {
            throw new ForbiddenException("Point de mesure désactivé");
        }
        return point;
    }

    private IngestOut ingestOne(MeasurementPoint point, MeasurementIn data, String source) {
        if (data.distanceCm() == null && (data.readingsCm() == null || data.readingsCm().isEmpty())) {
            throw new BadRequestException("Fournir distance_cm ou readings_cm");
        }
        Instant now = Instant.now();
        Instant measuredAt = resolveTimestamp(data.measuredAt(), now);
        var cfg = AnalysisService.PointConfig.fromPoint(point);

        double distance;
        int kept;
        if (data.readingsCm() != null && !data.readingsCm().isEmpty()) {
            var filtered = analysis.filterReadings(data.readingsCm());
            distance = filtered.distanceCm();
            kept = filtered.keptCount();
        } else {
            distance = data.distanceCm();
            kept = 1;
        }

        double height = analysis.waterHeightCm(cfg, distance);
        Instant windowStart = measuredAt.minus(Duration.ofMinutes(props.getRiseWindowMinutes()));
        List<AnalysisService.HistorySample> history = measurementRepo.findWindow(point.getId(), windowStart, measuredAt)
                .stream()
                .map(m -> new AnalysisService.HistorySample(m.getMeasuredAt(), m.getWaterHeightCm()))
                .toList();
        Double rise = analysis.computeRiseRate(measuredAt, height, history, props.getRiseWindowMinutes());

        var ev = analysis.evaluate(cfg, distance, data.distanceAvalCm(), data.obstructionDistanceCm(), rise);

        Measurement m = new Measurement();
        m.setPoint(point);
        m.setMeasuredAt(measuredAt);
        m.setReceivedAt(now);
        m.setSource(source);
        m.setSimulated(Boolean.TRUE.equals(data.simulated()) || point.isSimulated());
        m.setDistanceCm(distance);
        m.setReadingsCount(kept);
        m.setDistanceAvalCm(data.distanceAvalCm());
        m.setObstructionDistanceCm(data.obstructionDistanceCm());
        m.setWaterHeightCm(ev.waterHeightCm());
        m.setWaterLevelPct(ev.waterLevelPct());
        m.setRiseRateCmMin(ev.riseRateCmMin());
        m.setObstructionPct(ev.obstructionPct());
        m.setObstructionClass(ev.obstructionClass());
        m.setBlockageDetected(ev.blockageDetected());
        m.setAlertLevel(ev.level());
        m = measurementRepo.save(m);

        boolean isLatest = point.getLastSeenAt() == null || !measuredAt.isBefore(point.getLastSeenAt());
        Alert alert = null;
        if (isLatest) {
            point.setLastSeenAt(measuredAt);
            point.setWaterHeightCm(ev.waterHeightCm());
            point.setWaterLevelPct(ev.waterLevelPct());
            point.setRiseRateCmMin(ev.riseRateCmMin());
            point.setObstructionPct(ev.obstructionPct());
            point.setObstructionClass(ev.obstructionClass());
            point.setBlockageDetected(ev.blockageDetected());
            alert = alerting.updateAlertState(point, m, ev);
            point.setCurrentLevel(ev.level());
            pointRepo.save(point);
            wsHandler.publishAfterCommit(wsHandler.measurementEvent(point, m));
        }

        if (alert != null) {
            wsHandler.publishAfterCommit(wsHandler.alertEvent(alert, "alert_created"));
            dispatch.dispatchAlert(alert.getId());
        }

        return new IngestOut(
                measurementTransformer.toOut(m),
                ev.level(),
                alert != null ? alert.getId() : null,
                ev.reasons(),
                isLatest
        );
    }

    private Instant resolveTimestamp(Instant provided, Instant now) {
        if (provided == null) return now;
        if (provided.isAfter(now.plus(MAX_FUTURE_SKEW)) || provided.isBefore(now.minus(MAX_PAST_AGE))) {
            return now;
        }
        return provided;
    }
}
