package com.intelliflood.service;

import com.intelliflood.dto.*;
import com.intelliflood.entity.CitizenReport;
import com.intelliflood.entity.DeviceToken;
import com.intelliflood.entity.Subscriber;
import com.intelliflood.entity.Zone;
import com.intelliflood.enums.ReportStatus;
import com.intelliflood.exception.AppException;
import com.intelliflood.exception.InternalErrorException;
import com.intelliflood.exception.NotFoundException;
import com.intelliflood.repository.CitizenReportRepository;
import com.intelliflood.repository.DeviceTokenRepository;
import com.intelliflood.repository.SubscriberRepository;
import com.intelliflood.repository.ZoneRepository;
import com.intelliflood.security.ApiKeyService;
import com.intelliflood.transformer.ReportTransformer;
import com.intelliflood.transformer.SubscriptionTransformer;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class CitizenService {

    private final ZoneRepository zoneRepo;
    private final SubscriberRepository subscriberRepo;
    private final DeviceTokenRepository deviceRepo;
    private final CitizenReportRepository reportRepo;
    private final PhoneService phoneService;
    private final ApiKeyService apiKeyService;
    private final SubscriptionTransformer subscriptionTransformer;
    private final ReportTransformer reportTransformer;

    public CitizenService(
            ZoneRepository zoneRepo,
            SubscriberRepository subscriberRepo,
            DeviceTokenRepository deviceRepo,
            CitizenReportRepository reportRepo,
            PhoneService phoneService,
            ApiKeyService apiKeyService,
            SubscriptionTransformer subscriptionTransformer,
            ReportTransformer reportTransformer
    ) {
        this.zoneRepo = zoneRepo;
        this.subscriberRepo = subscriberRepo;
        this.deviceRepo = deviceRepo;
        this.reportRepo = reportRepo;
        this.phoneService = phoneService;
        this.apiKeyService = apiKeyService;
        this.subscriptionTransformer = subscriptionTransformer;
        this.reportTransformer = reportTransformer;
    }

    @Transactional
    public SubscriptionOut subscribe(SubscriptionIn payload) {
        try {
            String phone = phoneService.normalize(payload.phone());
            Zone zone = zoneRepo.findById(payload.zoneId())
                    .orElseThrow(() -> new NotFoundException("Zone introuvable"));
            var existing = subscriberRepo.findByPhone(phone);
            if (existing.isPresent()) {
                return subscriptionTransformer.toOut(existing.get(), false, true);
            }
            Subscriber sub = new Subscriber();
            sub.setPhone(phone);
            sub.setZone(zone);
            sub.setToken(apiKeyService.generateToken(32));
            sub = subscriberRepo.save(sub);
            return subscriptionTransformer.toOut(sub, true, false);
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de l'inscription aux alertes", ex);
        }
    }

    @Transactional
    public SubscriptionOut changeZone(String token, SubscriptionUpdate payload) {
        try {
            Subscriber sub = subscriberRepo.findByToken(token)
                    .orElseThrow(() -> new NotFoundException("Inscription introuvable"));
            Zone zone = zoneRepo.findById(payload.zoneId())
                    .orElseThrow(() -> new NotFoundException("Zone introuvable"));
            sub.setZone(zone);
            sub = subscriberRepo.save(sub);
            return subscriptionTransformer.toOut(sub, false, false);
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors du changement de quartier", ex);
        }
    }

    @Transactional
    public void unsubscribe(String token) {
        try {
            Subscriber sub = subscriberRepo.findByToken(token)
                    .orElseThrow(() -> new NotFoundException("Inscription introuvable"));
            subscriberRepo.delete(sub);
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la désinscription", ex);
        }
    }

    @Transactional
    public void registerDevice(DeviceIn payload) {
        try {
            if (payload.zoneId() != null && !zoneRepo.existsById(payload.zoneId())) {
                throw new NotFoundException("Zone introuvable");
            }
            DeviceToken dev = deviceRepo.findByToken(payload.token()).orElseGet(DeviceToken::new);
            dev.setToken(payload.token());
            dev.setPlatform(payload.platform() != null ? payload.platform() : "android");
            dev.setZoneId(payload.zoneId());
            dev.setActive(true);
            dev.setLastSeenAt(Instant.now());
            deviceRepo.save(dev);
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de l'enregistrement de l'appareil", ex);
        }
    }

    @Transactional
    public void unregisterDevice(DeviceUnregister payload) {
        try {
            deviceRepo.findByToken(payload.token()).ifPresent(deviceRepo::delete);
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la suppression de l'appareil", ex);
        }
    }

    @Transactional
    public ReportOut createReport(ReportIn payload) {
        try {
            if (payload.zoneId() != null && !zoneRepo.existsById(payload.zoneId())) {
                throw new NotFoundException("Zone introuvable");
            }
            CitizenReport report = reportTransformer.toEntity(payload);
            report = reportRepo.save(report);
            return reportTransformer.toOut(report);
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la création du signalement", ex);
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<ReportOut> listVerifiedReports(Long zoneId, int page, int size) {
        try {
            var pageable = PageRequest.of(page, size);
            var res = zoneId != null
                    ? reportRepo.findByStatusAndZoneIdOrderByCreatedAtDesc(ReportStatus.VERIFIED.getValue(), zoneId, pageable)
                    : reportRepo.findByStatusOrderByCreatedAtDesc(ReportStatus.VERIFIED.getValue(), pageable);
            return PageResponse.from(res.map(reportTransformer::toOut));
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la récupération des signalements", ex);
        }
    }
}
