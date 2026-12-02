package com.intelliflood;

import com.intelliflood.config.IntelliFloodProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
@EnableConfigurationProperties(IntelliFloodProperties.class)
public class IntelliFloodApplication {
    public static void main(String[] args) {
        SpringApplication.run(IntelliFloodApplication.class, args);
    }
}
