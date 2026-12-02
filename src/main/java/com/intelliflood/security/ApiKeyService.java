package com.intelliflood.security;

import com.intelliflood.config.IntelliFloodProperties;
import com.intelliflood.entity.MeasurementPoint;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class ApiKeyService {

    private static final SecureRandom RNG = new SecureRandom();
    private final IntelliFloodProperties props;

    public ApiKeyService(IntelliFloodProperties props) {
        this.props = props;
    }

    public String hashKey(String key) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 indisponible", ex);
        }
    }

    public String generateApiKey() {
        return "if_" + generateToken(32);
    }

    public String generateToken(int bytes) {
        byte[] buf = new byte[bytes];
        RNG.nextBytes(buf);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(buf);
    }

    public boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) return false;
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    public boolean isAdminKeyValid(String provided) {
        return provided != null && constantTimeEquals(provided, props.getAdminApiKey());
    }

    public boolean isGlobalSensorKeyValid(String provided) {
        String global = props.getSensorApiKey();
        return provided != null && global != null && !global.isBlank() && constantTimeEquals(provided, global);
    }

    public boolean isSensorKeyValid(MeasurementPoint point, String provided) {
        if (provided == null || provided.isBlank()) return false;
        if (isGlobalSensorKeyValid(provided)) return true;
        return point != null && point.getApiKeyHash() != null
                && constantTimeEquals(hashKey(provided), point.getApiKeyHash());
    }
}
