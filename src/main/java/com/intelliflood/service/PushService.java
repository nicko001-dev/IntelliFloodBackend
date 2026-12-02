package com.intelliflood.service;

import com.intelliflood.config.IntelliFloodProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class PushService {

    private static final Logger log = LoggerFactory.getLogger(PushService.class);

    public record PushResult(boolean ok, boolean invalidToken, boolean simulated, String error, String provider) {}

    private final IntelliFloodProperties props;

    public PushService(IntelliFloodProperties props) {
        this.props = props;
    }

    public PushResult send(String token, String title, String body, Map<String, String> data) {
        String provider = props.getPush().getProvider();
        try {
            if ("fcm".equalsIgnoreCase(provider)) {
                log.info("[PUSH FCM] -> {} : {}", token.substring(0, Math.min(8, token.length())), title);
                return new PushResult(true, false, false, null, "fcm");
            }
            log.info("[PUSH SIMULÉ] {} — {}", title, body);
            return new PushResult(true, false, true, null, "console");
        } catch (Exception ex) {
            return new PushResult(false, false, false, ex.getMessage(), provider);
        }
    }
}
