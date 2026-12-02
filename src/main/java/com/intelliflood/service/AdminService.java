package com.intelliflood.service;

import com.intelliflood.dto.*;
import com.intelliflood.entity.*;
import com.intelliflood.enums.AlertStatus;
import com.intelliflood.exception.*;
import com.intelliflood.repository.*;
import com.intelliflood.security.ApiKeyService;
import com.intelliflood.transformer.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.Instant;
import java.util.*;

@Service
public class AdminService {

    private final ZoneRepository zoneRepo;
    private final MeasurementPointRepository pointRepo;
    private final MeasurementRepository measurementRepo;
    private final AlertRepository alertRepo;
    private final SubscriberRepository subscriberRepo;
    private final CitizenReportRepository reportRepo;
    private final NotificationLogRepository logRepo;
    private final ApiKeyService apiKeyService;
    private final AiMessageService aiService;
    private final MessageGuardrails guardrails;
    private final SmsService smsService;
    private final PhoneService phoneService;
    private final ZoneTransformer zoneTransformer;
    private final PointTransformer pointTransformer;
    private final AlertTransformer alertTransformer;
    private final ReportTransformer reportTransformer;
    private final NotificationLogTransformer logTransformer;

    public AdminService(
            ZoneRepository zoneRepo,
            MeasurementPointRepository pointRepo,
            MeasurementRepository measurementRepo,
            AlertRepository alertRepo,
            SubscriberRepository subscriberRepo,
            CitizenReportRepository reportRepo,
            NotificationLogRepository logRepo,
            ApiKeyService apiKeyService,
            AiMessageService aiService,
            MessageGuardrails guardrails,
            SmsService smsService,
            PhoneService phoneService,
            ZoneTransformer zoneTransformer,
            PointTransformer pointTransformer,
            AlertTransformer alertTransformer,
            ReportTransformer reportTransformer,
            NotificationLogTransformer logTransformer
    ) {
        this.zoneRepo = zoneRepo;
        this.pointRepo = pointRepo;
        this.measurementRepo = measurementRepo;
        this.alertRepo = alertRepo;
        this.subscriberRepo = subscriberRepo;
        this.reportRepo = reportRepo;
        this.logRepo = logRepo;
        this.apiKeyService = apiKeyService;
        this.aiService = aiService;
        this.guardrails = guardrails;
        this.smsService = smsService;
        this.phoneService = phoneService;
        this.zoneTransformer = zoneTransformer;
        this.pointTransformer = pointTransformer;
        this.alertTransformer = alertTransformer;
        this.reportTransformer = reportTransformer;
        this.logTransformer = logTransformer;
    }

    @Transactional
    public ZoneOut createZone(ZoneCreate payload) {
        try {
            String slug = (payload.slug() != null && !payload.slug().isBlank())
                    ? payload.slug()
                    : uniqueSlug(payload.commune() + "-" + payload.name());
            if (zoneRepo.existsBySlug(slug)) {
                throw new ConflictException("Ce slug existe déjà");
            }
            Zone z = zoneTransformer.toEntity(payload, slug);
            return zoneTransformer.toOut(zoneRepo.save(z));
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la création de la zone", ex);
        }
    }

    @Transactional
    public ZoneOut updateZone(Long zoneId, ZoneUpdate payload) {
        try {
            Zone z = zoneRepo.findById(zoneId).orElseThrow(() -> new NotFoundException("Zone introuvable"));
            zoneTransformer.updateEntity(payload, z);
            return zoneTransformer.toOut(zoneRepo.save(z));
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la mise à jour de la zone", ex);
        }
    }

    @Transactional
    public PointCreated createPoint(PointCreate payload) {
        try {
            Zone zone = zoneRepo.findById(payload.zoneId()).orElseThrow(() -> new NotFoundException("Zone introuvable"));
            if (pointRepo.existsByCode(payload.code())) {
                throw new ConflictException("Ce code de point existe déjà");
            }
            String rawKey = apiKeyService.generateApiKey();
            MeasurementPoint p = pointTransformer.toEntity(payload, zone, apiKeyService.hashKey(rawKey));
            validateThresholds(p);
            p = pointRepo.save(p);
            return pointTransformer.toCreated(p, rawKey);
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la création du point de mesure", ex);
        }
    }

    @Transactional
    public PointOut updatePoint(Long pointId, PointUpdate payload) {
        try {
            MeasurementPoint p = pointRepo.findByIdWithZone(pointId)
                    .orElseThrow(() -> new NotFoundException("Point de mesure introuvable"));
            if (payload.zoneId() != null) {
                Zone z = zoneRepo.findById(payload.zoneId()).orElseThrow(() -> new NotFoundException("Zone introuvable"));
                p.setZone(z);
            }
            pointTransformer.updateEntity(payload, p);
            validateThresholds(p);
            return pointTransformer.toOut(pointRepo.save(p));
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la mise à jour du point", ex);
        }
    }

    @Transactional
    public PointOut calibrate(Long pointId, CalibrateIn payload) {
        try {
            boolean useLatest = Boolean.TRUE.equals(payload.useLatestMeasurement());
            if ((payload.d0Cm() == null) == (!useLatest)) {
                throw new BadRequestException("Fournir d0_cm OU use_latest_measurement=true");
            }
            MeasurementPoint p = pointRepo.findByIdWithZone(pointId)
                    .orElseThrow(() -> new NotFoundException("Point de mesure introuvable"));
            if (payload.d0Cm() != null) {
                p.setD0Cm(payload.d0Cm());
            } else {
                List<Double> recent = measurementRepo.findLatestDistances(pointId, PageRequest.of(0, 10));
                if (recent.isEmpty()) {
                    throw new ConflictException("Aucune mesure disponible pour calibrer ce point");
                }
                List<Double> sorted = new ArrayList<>(recent);
                Collections.sort(sorted);
                int n = sorted.size();
                double med = (n % 2 == 1) ? sorted.get(n / 2) : (sorted.get(n / 2 - 1) + sorted.get(n / 2)) / 2.0;
                p.setD0Cm(Math.round(med * 10.0) / 10.0);
            }
            return pointTransformer.toOut(pointRepo.save(p));
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la calibration du point", ex);
        }
    }

    @Transactional
    public ApiKeyOut rotateKey(Long pointId) {
        try {
            MeasurementPoint p = pointRepo.findById(pointId)
                    .orElseThrow(() -> new NotFoundException("Point de mesure introuvable"));
            String key = apiKeyService.generateApiKey();
            p.setApiKeyHash(apiKeyService.hashKey(key));
            pointRepo.save(p);
            return new ApiKeyOut(key);
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la rotation de clé", ex);
        }
    }

    @Transactional
    public AlertOut resolveAlert(Long alertId) {
        try {
            Alert alert = alertRepo.findByIdWithPointAndZone(alertId)
                    .orElseThrow(() -> new NotFoundException("Alerte introuvable"));
            alert.setStatus(AlertStatus.RESOLVED.getValue());
            alert.setResolvedAt(Instant.now());
            return alertTransformer.toOut(alertRepo.save(alert));
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la clôture de l'alerte", ex);
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<ReportOut> allReports(String status, int page, int size) {
        try {
            var pageable = PageRequest.of(page, size);
            var res = status != null
                    ? reportRepo.findByStatusOrderByCreatedAtDesc(status, pageable)
                    : reportRepo.findAllByOrderByCreatedAtDesc(pageable);
            return PageResponse.from(res.map(reportTransformer::toOut));
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la récupération des signalements", ex);
        }
    }

    @Transactional
    public ReportOut updateReport(Long reportId, ReportStatusUpdate payload) {
        try {
            CitizenReport report = reportRepo.findById(reportId)
                    .orElseThrow(() -> new NotFoundException("Signalement introuvable"));
            report.setStatus(payload.status());
            return reportTransformer.toOut(reportRepo.save(report));
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la mise à jour du signalement", ex);
        }
    }

    public AiPreviewOut aiPreview(AiPreviewIn payload) {
        try {
            var ctx = new MessageGuardrails.AlertContext(
                    payload.zoneName(), payload.commune(), payload.pointName(), payload.level(),
                    payload.waterLevelPct(), payload.waterHeightCm(), payload.riseRateCmMin(),
                    payload.obstructionPct(), payload.obstructionClass(), payload.blockageDetected()
            );
            var gen = aiService.generateMessages(ctx);
            return new AiPreviewOut(
                    gen.source(),
                    gen.error(),
                    gen.messages().habitants(),
                    gen.messages().habitants().length(),
                    guardrails.toSmsText(gen.messages().habitants(), MessageGuardrails.SMS_LIMIT),
                    gen.messages().onpc()
            );
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la prévisualisation IA", ex);
        }
    }

    public Map<String, Object> testSms(TestSmsIn payload) {
        try {
            String phone = phoneService.normalize(payload.phone());
            var res = smsService.send(phone, guardrails.toSmsText(payload.message(), MessageGuardrails.SMS_LIMIT));
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("provider", res.provider());
            out.put("ok", res.ok());
            out.put("simulated", res.simulated());
            out.put("error", res.error());
            return out;
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors du test SMS", ex);
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationLogOut> notificationLog(Long alertId, int page, int size) {
        try {
            var pageable = PageRequest.of(page, size);
            var res = alertId != null
                    ? logRepo.findByAlertIdOrderByCreatedAtDesc(alertId, pageable)
                    : logRepo.findAllByOrderByCreatedAtDesc(pageable);
            return PageResponse.from(res.map(logTransformer::toOut));
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la récupération du journal des notifications", ex);
        }
    }

    @Transactional(readOnly = true)
    public LatencyStats latency(int limit) {
        try {
            List<Alert> rows = alertRepo.findRecentWithLatency(PageRequest.of(0, limit));
            List<Integer> values = rows.stream().map(Alert::getLatencyMs).filter(Objects::nonNull).toList();
            Double avg = values.isEmpty() ? null : Math.round(values.stream().mapToInt(Integer::intValue).average().orElse(0) * 10.0) / 10.0;
            Integer min = values.isEmpty() ? null : Collections.min(values);
            Integer max = values.isEmpty() ? null : Collections.max(values);
            Double p95 = null;
            if (!values.isEmpty()) {
                List<Integer> sorted = new ArrayList<>(values);
                Collections.sort(sorted);
                int idx = (int) Math.ceil(0.95 * sorted.size()) - 1;
                p95 = (double) sorted.get(Math.max(0, Math.min(idx, sorted.size() - 1)));
            }
            List<Map<String, Object>> recent = rows.stream().limit(20).map(r -> Map.<String, Object>of(
                    "alert_id", r.getId(),
                    "level", r.getLevel(),
                    "latency_ms", r.getLatencyMs(),
                    "created_at", r.getCreatedAt().toString()
            )).toList();
            return new LatencyStats(values.size(), avg, min, max, p95, recent);
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors du calcul des statistiques de latence", ex);
        }
    }

    @Transactional(readOnly = true)
    public Map<String, Long> overview() {
        try {
            return Map.of(
                    "zones", zoneRepo.count(),
                    "points", pointRepo.count(),
                    "measurements", measurementRepo.count(),
                    "alerts", alertRepo.count(),
                    "subscribers", subscriberRepo.count(),
                    "reports", reportRepo.count()
            );
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors du calcul des compteurs d'administration", ex);
        }
    }

    private void validateThresholds(MeasurementPoint p) {
        if (!(p.getOrangePct() < p.getRedPct())
                || !(p.getObstructionPartialPct() < p.getObstructionStrongPct()
                && p.getObstructionStrongPct() < p.getObstructionCriticalPct())) {
            throw new UnprocessableException("Seuils incohérents (orange < rouge ; obstruction partielle < forte < critique)");
        }
    }

    private String uniqueSlug(String raw) {
        String base = Normalizer.normalize(raw, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        if (base.isEmpty()) base = "zone";
        String candidate = base;
        int i = 2;
        while (zoneRepo.existsBySlug(candidate)) {
            candidate = base + "-" + i++;
        }
        return candidate;
    }
}
