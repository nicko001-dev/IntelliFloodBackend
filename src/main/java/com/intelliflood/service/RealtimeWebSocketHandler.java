package com.intelliflood.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.intelliflood.entity.Alert;
import com.intelliflood.entity.Measurement;
import com.intelliflood.entity.MeasurementPoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

@Component
public class RealtimeWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(RealtimeWebSocketHandler.class);
    private final Set<WebSocketSession> sessions = new CopyOnWriteArraySet<>();
    private final ObjectMapper mapper;

    public RealtimeWebSocketHandler(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessions.add(session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        try {
            if ("ping".equals(message.getPayload())) {
                session.sendMessage(new TextMessage("{\"type\":\"pong\"}"));
            }
        } catch (Exception ex) {
            log.debug("Erreur pong WS : {}", ex.getMessage());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session);
    }

    public int getClientCount() {
        return sessions.size();
    }

    public void publish(Map<String, Object> event) {
        if (sessions.isEmpty()) return;
        try {
            String json = mapper.writeValueAsString(event);
            TextMessage msg = new TextMessage(json);
            for (WebSocketSession s : sessions) {
                if (s.isOpen()) {
                    try {
                        s.sendMessage(msg);
                    } catch (Exception ex) {
                        sessions.remove(s);
                    }
                } else {
                    sessions.remove(s);
                }
            }
        } catch (Exception ex) {
            log.warn("Erreur sérialisation WS : {}", ex.getMessage());
        }
    }

    public void publishAfterCommit(Map<String, Object> event) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    publish(event);
                }
            });
        } else {
            publish(event);
        }
    }

    public Map<String, Object> measurementEvent(MeasurementPoint p, Measurement m) {
        Map<String, Object> ev = new LinkedHashMap<>();
        ev.put("type", "measurement");
        ev.put("point_id", p.getId());
        ev.put("point_code", p.getCode());
        ev.put("level", m.getAlertLevel());
        ev.put("water_height_cm", m.getWaterHeightCm());
        ev.put("water_level_pct", m.getWaterLevelPct());
        ev.put("rise_rate_cm_min", m.getRiseRateCmMin());
        ev.put("obstruction_pct", m.getObstructionPct());
        ev.put("obstruction_class", m.getObstructionClass());
        ev.put("blockage_detected", m.isBlockageDetected());
        ev.put("measured_at", m.getMeasuredAt().toString());
        return ev;
    }

    public Map<String, Object> alertEvent(Alert a, String eventType) {
        Map<String, Object> alertMap = new LinkedHashMap<>();
        alertMap.put("id", a.getId());
        alertMap.put("point_id", a.getPoint().getId());
        alertMap.put("level", a.getLevel());
        alertMap.put("status", a.getStatus());
        alertMap.put("reason", a.getReason());
        alertMap.put("message_residents", a.getMessageResidents());
        alertMap.put("message_source", a.getMessageSource());
        alertMap.put("created_at", a.getCreatedAt().toString());
        return Map.of("type", eventType, "alert", alertMap);
    }
}
