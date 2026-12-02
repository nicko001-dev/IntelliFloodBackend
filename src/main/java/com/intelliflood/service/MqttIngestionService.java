package com.intelliflood.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intelliflood.config.IntelliFloodProperties;
import com.intelliflood.dto.MeasurementIn;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.eclipse.paho.client.mqttv3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class MqttIngestionService {

    private static final Logger log = LoggerFactory.getLogger(MqttIngestionService.class);

    private final IntelliFloodProperties props;
    private final IngestionService ingestionService;
    private final ObjectMapper mapper;
    private MqttClient client;

    public MqttIngestionService(IntelliFloodProperties props, IngestionService ingestionService, ObjectMapper mapper) {
        this.props = props;
        this.ingestionService = ingestionService;
        this.mapper = mapper;
    }

    @PostConstruct
    public void start() {
        if (!props.getMqtt().isEnabled()) return;
        try {
            String uri = "tcp://" + props.getMqtt().getHost() + ":" + props.getMqtt().getPort();
            client = new MqttClient(uri, MqttClient.generateClientId());
            MqttConnectOptions opts = new MqttConnectOptions();
            opts.setAutomaticReconnect(true);
            opts.setCleanSession(true);
            if (props.getMqtt().getUsername() != null && !props.getMqtt().getUsername().isBlank()) {
                opts.setUserName(props.getMqtt().getUsername());
                opts.setPassword(props.getMqtt().getPassword().toCharArray());
            }
            client.setCallback(new MqttCallback() {
                @Override public void connectionLost(Throwable cause) { log.warn("MQTT déconnecté : {}", cause.getMessage()); }
                @Override public void messageArrived(String topic, MqttMessage message) { handleMessage(topic, message.getPayload()); }
                @Override public void deliveryComplete(IMqttDeliveryToken token) {}
            });
            client.connect(opts);
            client.subscribe(props.getMqtt().getTopic());
            log.info("MQTT connecté à {}, abonnement à {}", uri, props.getMqtt().getTopic());
        } catch (Exception ex) {
            log.error("Impossible de démarrer le client MQTT : {}", ex.getMessage());
        }
    }

    public boolean handleMessage(String topic, byte[] payload) {
        String[] parts = topic.split("/");
        if (parts.length != 4 || !"intelliflood".equals(parts[0]) || !"points".equals(parts[1]) || !"measurements".equals(parts[3])) {
            return false;
        }
        String code = parts[2];
        try {
            JsonNode root = mapper.readTree(payload);
            String apiKey = root.has("api_key") ? root.get("api_key").asText(null) : null;
            Double dist = root.has("distance_cm") ? root.get("distance_cm").asDouble() : null;
            List<Double> readings = null;
            if (root.has("readings_cm") && root.get("readings_cm").isArray()) {
                readings = new ArrayList<>();
                for (JsonNode n : root.get("readings_cm")) readings.add(n.asDouble());
            }
            Double aval = root.has("distance_aval_cm") ? root.get("distance_aval_cm").asDouble() : null;
            Double obs = root.has("obstruction_distance_cm") ? root.get("obstruction_distance_cm").asDouble() : null;
            Instant measuredAt = root.has("measured_at") ? Instant.parse(root.get("measured_at").asText()) : null;
            Boolean simulated = root.has("simulated") ? root.get("simulated").asBoolean() : null;

            ingestionService.ingestMqtt(code, new MeasurementIn(code, dist, readings, aval, obs, measuredAt, simulated), apiKey);
            return true;
        } catch (Exception ex) {
            log.warn("Message MQTT rejeté pour {} : {}", code, ex.getMessage());
            return false;
        }
    }

    @PreDestroy
    public void stop() {
        if (client != null && client.isConnected()) {
            try {
                client.disconnect();
                client.close();
            } catch (Exception ignored) {}
        }
    }
}
