package com.ringpass.security;

import com.ringpass.dto.AuthDtos;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class TemporaryPasswordTest {
    @Test
    void siempreCumpleLaPoliticaYNoSeRepite() {
        Set<String> vistas = new HashSet<>();
        for (int i = 0; i < 2000; i++) {
            String p = TemporaryPassword.generate();
            assertThat(p).hasSize(12).matches(AuthDtos.PASSWORD_REGEX).doesNotContainPattern("[0O1lI]");
            vistas.add(p);
        }
        assertThat(vistas).hasSize(2000);
    }
}
