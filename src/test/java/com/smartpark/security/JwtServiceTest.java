package com.smartpark.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.smartpark.config.SmartParkProperties;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");
    private final SmartParkProperties props = new SmartParkProperties(
            new SmartParkProperties.Auth("admin", "admin123"),
            new SmartParkProperties.Jwt("test-secret-test-secret-test-secret-0123456789", 60), null);

    private JwtService at(Instant t) {
        return new JwtService(props, Clock.fixed(t, ZoneOffset.UTC));
    }

    @Test
    void generatedToken_roundTripsUsername() {
        JwtService s = at(T0);
        assertThat(s.extractUsername(s.generateToken("admin"))).contains("admin");
    }

    @Test
    void expiredToken_returnsEmpty() {
        String token = at(T0).generateToken("admin");
        assertThat(at(T0.plusSeconds(61 * 60)).extractUsername(token)).isEmpty();
    }

    @Test
    void tamperedToken_returnsEmpty() {
        JwtService s = at(T0);
        String token = s.generateToken("admin");
        String bad = token.substring(0, token.length() - 4) + (token.endsWith("AAAA") ? "BBBB" : "AAAA");
        assertThat(s.extractUsername(bad)).isEmpty();
    }

    @Test
    void garbage_returnsEmpty() {
        assertThat(at(T0).extractUsername("not.a.jwt")).isEmpty();
    }
}
