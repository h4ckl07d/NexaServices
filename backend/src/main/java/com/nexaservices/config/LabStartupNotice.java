package com.nexaservices.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;

/**
 * Logs a single, mode-independent reminder that this deployment is a training
 * target. It does not expose vulnerability state through HTTP or the UI.
 */
@Component
public class LabStartupNotice implements ApplicationListener<ApplicationStartedEvent> {

    private static final Logger log = LoggerFactory.getLogger(LabStartupNotice.class);

    @Value("${server.address:127.0.0.1}")
    private String serverAddress;

    @Value("${server.port:8080}")
    private int serverPort;

    @Override
    public void onApplicationEvent(@NonNull ApplicationStartedEvent event) {
        log.warn("=================================================================");
        log.warn("  NEXA SERVICES IS A DELIBERATELY VULNERABLE TRAINING LAB");
        log.warn("  FOR AUTHORIZED LOCAL TRAINING USE ONLY");
        log.warn("  DO NOT EXPOSE THIS INSTANCE TO UNTRUSTED NETWORKS");
        log.warn("  Backend listener: {}:{}", serverAddress, serverPort);
        log.warn("=================================================================");
    }
}
