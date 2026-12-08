package com.islanacarvalho.userhub.infrastructure.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * @param secret     HMAC key, at least 32 bytes (256 bits). Provided via the JWT_SECRET env variable.
 * @param expiration token lifetime, e.g. PT1H.
 */
@Validated
@ConfigurationProperties(prefix = "jwt")
public record JwtProperties(@NotBlank String secret, @NotNull Duration expiration) {
}
