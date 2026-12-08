package com.islanacarvalho.userhub.infrastructure.security;

import com.islanacarvalho.userhub.infrastructure.entities.Role;
import com.islanacarvalho.userhub.infrastructure.entities.User;
import io.jsonwebtoken.security.WeakKeyException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "test-secret-0123456789abcdef0123456789";
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private final User user = User.builder().id(42L).email("ana@example.com").role(Role.USER).build();

    @Test
    void validToken_returnsUserId() {
        JwtService service = service(SECRET, NOW);

        assertThat(service.extractUserId(service.generateToken(user))).contains(42L);
    }

    @Test
    void expiredToken_isRejected() {
        String token = service(SECRET, NOW).generateToken(user);

        assertThat(service(SECRET, NOW.plus(Duration.ofHours(2))).extractUserId(token)).isEmpty();
    }

    @Test
    void tokenSignedWithAnotherKey_isRejected() {
        String token = service("another-secret-0123456789abcdef012345", NOW).generateToken(user);

        assertThat(service(SECRET, NOW).extractUserId(token)).isEmpty();
    }

    @Test
    void garbageToken_isRejected() {
        assertThat(service(SECRET, NOW).extractUserId("not-a-jwt")).isEmpty();
    }

    @Test
    void shortSecret_failsFast() {
        assertThatThrownBy(() -> service("too-short", NOW)).isInstanceOf(WeakKeyException.class);
    }

    private static JwtService service(String secret, Instant now) {
        return new JwtService(new JwtProperties(secret, Duration.ofHours(1)), Clock.fixed(now, ZoneOffset.UTC));
    }
}
