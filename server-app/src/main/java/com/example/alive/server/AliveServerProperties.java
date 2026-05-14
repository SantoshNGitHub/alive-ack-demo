package com.example.alive.server;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "alive.server")
public record AliveServerProperties(
        int port,
        Duration acknowledgementInterval
) {
    public AliveServerProperties {
        if (port == 0) {
            port = 9090;
        }
        if (acknowledgementInterval == null) {
            acknowledgementInterval = Duration.ofSeconds(5);
        }
    }
}
