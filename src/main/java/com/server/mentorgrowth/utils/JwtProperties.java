package com.server.mentorgrowth.utils;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "jwt")
public record JwtProperties(
        Secret secret,
        @DefaultValue("43200000")
        long accessTokenTtlMs,
        @DefaultValue("604800000")
        long refreshTokenTtlMs
) {
        public record Secret(String key) {}
}

