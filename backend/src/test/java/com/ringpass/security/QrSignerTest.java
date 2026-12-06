package com.ringpass.security;

import com.ringpass.config.RingPassProperties;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QrSignerTest {
    static QrSigner signer(String secret) {
        return new QrSigner(new RingPassProperties(null, new RingPassProperties.Qr(secret), null, null, false, null));
    }

    final QrSigner s = signer("q".repeat(40));

    @Test
    void firmaYVerifica() {
        String code = QrSigner.newCode();
        String qr = s.payload(15, code);
        assertThat(qr).startsWith("RP1.15.").doesNotContain("@");
        assertThat(s.verify(qr)).hasValueSatisfying(p -> {
            assertThat(p.ticketId()).isEqualTo(15);
            assertThat(p.code()).isEqualTo(code);
        });
    }

    @Test
    void rechazaAlteradosYAjenos() {
        String qr = s.payload(15, QrSigner.newCode());
        assertThat(s.verify(qr.replace("RP1.15.", "RP1.16."))).isEmpty();
        assertThat(s.verify(qr.substring(0, qr.length() - 1) + "x")).isEmpty();
        assertThat(signer("z".repeat(40)).verify(qr)).isEmpty();
        assertThat(s.verify("basura")).isEmpty();
        assertThat(s.verify(null)).isEmpty();
    }

    @Test
    void exigeSecretoLargo() {
        assertThatThrownBy(() -> signer("corto")).hasMessageContaining("QR_SECRET");
    }
}
