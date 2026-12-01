package com.intelliflood.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig implements WebMvcConfigurer {

    private final IntelliFloodProperties props;

    public CorsConfig(IntelliFloodProperties props) {
        this.props = props;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        var origins = props.getCorsOriginsList().toArray(String[]::new);
        boolean allowAll = origins.length == 1 && "*".equals(origins[0]);
        var reg = registry.addMapping("/**").allowedMethods("*").allowedHeaders("*");
        if (allowAll) {
            reg.allowedOriginPatterns("*").allowCredentials(false);
        } else {
            reg.allowedOrigins(origins).allowCredentials(true);
        }
    }
}
