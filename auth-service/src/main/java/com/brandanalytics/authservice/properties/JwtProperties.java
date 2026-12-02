package com.brandanalytics.authservice.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        Duration accessExpiration,
        Duration refreshExpiration,
        Resource privateKeyPath,
        Resource publicKeyPath
) {}
