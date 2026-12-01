package com.intelliflood.config;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

@Component
public class StartupValidator {

    private final IntelliFloodProperties props;

    public StartupValidator(IntelliFloodProperties props) {
        this.props = props;
    }

    @PostConstruct
    public void assertProductionReady() {
        if ("production".equalsIgnoreCase(props.getEnvironment())) {
            String key = props.getAdminApiKey();
            if (key == null || IntelliFloodProperties.DEFAULT_ADMIN_KEY.equals(key) || key.length() < 16) {
                throw new IllegalStateException("ADMIN_API_KEY doit être défini (16 caractères minimum) en production.");
            }
            if ("*".equals(props.getCorsOrigins().trim())) {
                throw new IllegalStateException("Définissez CORS_ORIGINS explicitement en production.");
            }
        }
    }
}
