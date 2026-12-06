package com.ringpass.security;

import com.ringpass.config.RingPassProperties;
import com.ringpass.model.Role;
import com.ringpass.model.User;
import org.junit.jupiter.api.Test;

import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {
    static RingPassProperties props(String secret) {
        return new RingPassProperties(new RingPassProperties.Jwt(secret, 8), null, null, null, false, null);
    }

    @Test
    void rechazaSecretosCortosOVacios() {
        assertThatThrownBy(() -> new JwtService(props("corto"), Clock.systemUTC()))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("JWT_SECRET");
        assertThatThrownBy(() -> new JwtService(props(null), Clock.systemUTC()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void unTokenFirmadoConOtroSecretoNoEsValido() {
        User u = new User();
        u.setId(7L);
        u.setEmail("a@b.mx");
        u.setRole(Role.ORGANIZER);
        var a = new JwtService(props("a".repeat(40)), Clock.systemUTC());
        var b = new JwtService(props("b".repeat(40)), Clock.systemUTC());

        String t = a.issue(u).value();
        assertThat(a.parse(t)).hasValueSatisfying(x -> {
            assertThat(x.id()).isEqualTo(7L);
            assertThat(x.role()).isEqualTo(Role.ORGANIZER);
        });
        assertThat(b.parse(t)).isEmpty();
    }
}
