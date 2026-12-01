package com.intelliflood.service;

import com.intelliflood.config.IntelliFloodProperties;
import com.intelliflood.entity.Alert;
import com.intelliflood.entity.DeviceToken;
import com.intelliflood.entity.NotificationLog;
import com.intelliflood.entity.Subscriber;
import com.intelliflood.enums.Channel;
import com.intelliflood.enums.NotificationStatus;
import com.intelliflood.repository.AlertRepository;
import com.intelliflood.repository.DeviceTokenRepository;
import com.intelliflood.repository.NotificationLogRepository;
import com.intelliflood.repository.SubscriberRepository;
import com.intelliflood.transformer.SubscriptionTransformer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class DispatchService {

    private static final Logger log = LoggerFactory.getLogger(DispatchService.class);

    private record DeviceSnapshot(Long id, String token, String platform) {}

    private record DispatchSnapshot(
            Long alertId,
            Long pointId,
            Long zoneId,
            String level,
            MessageGuardrails.AlertContext ctx,
            List<String> subscriberPhones,
            List<DeviceSnapshot> devices
    ) {}

    private final AlertRepository alertRepo;
    private final SubscriberRepository subscriberRepo;
    private final DeviceTokenRepository deviceRepo;
    private final NotificationLogRepository logRepo;
    private final AiMessageService aiService;
    private final MessageGuardrails guardrails;
    private final SmsService smsService;
    private final PushService pushService;
    private final EmailService emailService;
    private final RealtimeWebSocketHandler wsHandler;
    private final IntelliFloodProperties props;
    private final TransactionTemplate txTemplate;

    public DispatchService(
            AlertRepository alertRepo,
            SubscriberRepository subscriberRepo,
            DeviceTokenRepository deviceRepo,
            NotificationLogRepository logRepo,
            AiMessageService aiService,
            MessageGuardrails guardrails,
            SmsService smsService,
            PushService pushService,
            EmailService emailService,
            RealtimeWebSocketHandler wsHandler,
            IntelliFloodProperties props,
            TransactionTemplate txTemplate
    ) {
        this.alertRepo = alertRepo;
        this.subscriberRepo = subscriberRepo;
        this.deviceRepo = deviceRepo;
        this.logRepo = logRepo;
        this.aiService = aiService;
        this.guardrails = guardrails;
        this.smsService = smsService;
        this.pushService = pushService;
        this.emailService = emailService;
        this.wsHandler = wsHandler;
        this.props = props;
        this.txTemplate = txTemplate;
    }

    @Async
    public void dispatchAlert(Long alertId) {
        try {
            // 1) Transaction courte de lecture
            DispatchSnapshot snap = txTemplate.execute(status -> loadSnapshot(alertId));
            if (snap == null) return;

            // 2) Appels HTTP externes (IA, SMS, Push, Email) hors transaction DB
            var gen = aiService.generateMessages(snap.ctx());
            String messageResidents = gen.messages().habitants();
            String messageOnpc = gen.messages().onpc();

            List<NotificationLog> logs = new ArrayList<>();
            List<Long> invalidDeviceIds = new ArrayList<>();
            boolean isRed = "rouge".equals(snap.level());

            if (isRed || props.isSmsOnOrange()) {
                String smsText = guardrails.toSmsText(messageResidents, MessageGuardrails.SMS_LIMIT);
                for (String phone : snap.subscriberPhones()) {
                    var res = smsService.send(phone, smsText);
                    logs.add(entry(snap.alertId(), Channel.SMS, SubscriptionTransformer.maskPhone(phone), res.provider(), res.ok(), res.simulated(), res.error()));
                }
            }

            if (!snap.devices().isEmpty()) {
                String title = (isRed ? "Alerte rouge — " : "Pré-alerte — ") + snap.ctx().zoneName();
                Map<String, String> data = Map.of(
                        "alert_id", String.valueOf(snap.alertId()),
                        "point_id", String.valueOf(snap.pointId()),
                        "zone_id", String.valueOf(snap.zoneId()),
                        "level", snap.level()
                );
                for (DeviceSnapshot tok : snap.devices()) {
                    var res = pushService.send(tok.token(), title, messageResidents, data);
                    if (res.invalidToken()) invalidDeviceIds.add(tok.id());
                    String rec = tok.platform() + ":" + tok.token().substring(0, Math.min(8, tok.token().length())) + "…";
                    logs.add(entry(snap.alertId(), Channel.PUSH, rec, res.provider(), res.ok(), res.simulated(), res.error()));
                }
            }

            if (isRed || props.isOnpcNotifyOnOrange()) {
                String onpcText = guardrails.toSmsText(messageOnpc, MessageGuardrails.ONPC_LIMIT);
                for (String phone : props.getOnpcPhones()) {
                    var res = smsService.send(phone, onpcText);
                    logs.add(entry(snap.alertId(), Channel.SMS, "ONPC " + SubscriptionTransformer.maskPhone(phone), res.provider(), res.ok(), res.simulated(), res.error()));
                }
                String subject = "[IntelliFlood] Alerte " + snap.level().toUpperCase() + " — " + snap.ctx().zoneName();
                for (String addr : props.getOnpcEmailList()) {
                    var res = emailService.send(addr, subject, messageOnpc);
                    int at = addr.indexOf('@');
                    String masked = at > 1 ? addr.substring(0, 2) + "***" + addr.substring(at) : "***";
                    logs.add(entry(snap.alertId(), Channel.EMAIL, "ONPC " + masked, "smtp", res.ok(), res.simulated(), res.error()));
                }
            }

            // 3) Transaction courte d'écriture + publication WS après commit
            txTemplate.executeWithoutResult(status -> persistDispatchResult(
                    snap.alertId(), messageResidents, messageOnpc, gen.source(), gen.error(), logs, invalidDeviceIds
            ));
        } catch (Exception ex) {
            log.error("Échec de la diffusion de l'alerte {} : {}", alertId, ex.getMessage(), ex);
        }
    }

    private DispatchSnapshot loadSnapshot(Long alertId) {
        Alert alert = alertRepo.findByIdWithPointAndZone(alertId).orElse(null);
        if (alert == null) return null;
        var p = alert.getPoint();
        var z = p.getZone();
        var ctx = new MessageGuardrails.AlertContext(
                z.getName(), z.getCommune(), p.getName(), alert.getLevel(),
                alert.getWaterLevelPct(), alert.getWaterHeightCm(), alert.getRiseRateCmMin(),
                alert.getObstructionPct(), alert.getObstructionClass(), alert.isBlockageDetected()
        );
        List<String> phones = subscriberRepo.findByZoneIdAndActiveTrue(z.getId())
                .stream().map(Subscriber::getPhone).toList();
        List<DeviceSnapshot> devices = deviceRepo.findActiveForZone(z.getId())
                .stream().map(d -> new DeviceSnapshot(d.getId(), d.getToken(), d.getPlatform())).toList();
        return new DispatchSnapshot(alert.getId(), p.getId(), z.getId(), alert.getLevel(), ctx, phones, devices);
    }

    private void persistDispatchResult(
            Long alertId,
            String messageResidents,
            String messageOnpc,
            String messageSource,
            String aiError,
            List<NotificationLog> logs,
            List<Long> invalidDeviceIds
    ) {
        Alert alert = alertRepo.findByIdWithPointAndZone(alertId).orElse(null);
        if (alert == null) return;
        alert.setMessageResidents(messageResidents);
        alert.setMessageOnpc(messageOnpc);
        alert.setMessageSource(messageSource);
        alert.setAiError(aiError);

        if (!invalidDeviceIds.isEmpty()) {
            List<DeviceToken> invalidTokens = deviceRepo.findAllById(invalidDeviceIds);
            invalidTokens.forEach(t -> t.setActive(false));
            deviceRepo.saveAll(invalidTokens);
        }

        logRepo.saveAll(logs);
        boolean anyDelivered = logs.stream().anyMatch(l ->
                NotificationStatus.SENT.getValue().equals(l.getStatus())
                        || NotificationStatus.SIMULATED.getValue().equals(l.getStatus()));
        if (alert.getNotifiedAt() == null && anyDelivered) {
            Instant now = Instant.now();
            alert.setNotifiedAt(now);
            if (alert.getMeasurementReceivedAt() != null) {
                alert.setLatencyMs((int) Duration.between(alert.getMeasurementReceivedAt(), now).toMillis());
            }
        }
        alertRepo.save(alert);
        wsHandler.publishAfterCommit(wsHandler.alertEvent(alert, "alert_updated"));
    }

    private NotificationLog entry(Long alertId, Channel ch, String recipient, String provider, boolean ok, boolean sim, String err) {
        NotificationLog n = new NotificationLog();
        n.setAlertId(alertId);
        n.setChannel(ch.getValue());
        n.setRecipient(recipient);
        n.setProvider(provider);
        n.setStatus(!ok ? NotificationStatus.FAILED.getValue()
                : (sim ? NotificationStatus.SIMULATED.getValue() : NotificationStatus.SENT.getValue()));
        n.setError(err);
        return n;
    }
}
