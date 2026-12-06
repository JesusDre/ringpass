package com.ringpass.security;

import com.ringpass.config.RingPassProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;

/**
 * Contenido del QR: "RP1.{ticketId}.{code}.{firma}" con firma HMAC-SHA256 (RN-06).
 * Sin datos personales; sin la firma correcta el boleto es inválido aunque se adivine el id.
 */
@Component
public class QrSigner {
    private static final String PREFIX = "RP1";
    private static final SecureRandom RANDOM = new SecureRandom();
    private final byte[] key;

    public QrSigner(RingPassProperties props) {
        String secret = props.qr() == null ? null : props.qr().secret();
        if (secret == null || secret.length() < 32) {
            throw new IllegalStateException("QR_SECRET debe tener al menos 32 caracteres (openssl rand -base64 48)");
        }
        this.key = secret.getBytes(StandardCharsets.UTF_8);
    }

    public record Parsed(long ticketId, String code) {}

    /** Código aleatorio no adivinable de 16 caracteres. */
    public static String newCode() {
        byte[] b = new byte[12];
        RANDOM.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    public String payload(long ticketId, String code) {
        String body = PREFIX + "." + ticketId + "." + code;
        return body + "." + sign(body);
    }

    /** Devuelve el id y código si la firma es válida. */
    public Optional<Parsed> verify(String payload) {
        if (payload == null) return Optional.empty();
        String[] p = payload.trim().split("\\.");
        if (p.length != 4 || !PREFIX.equals(p[0])) return Optional.empty();
        String body = p[0] + "." + p[1] + "." + p[2];
        byte[] expected = sign(body).getBytes(StandardCharsets.US_ASCII);
        if (!MessageDigest.isEqual(expected, p[3].getBytes(StandardCharsets.US_ASCII))) return Optional.empty();
        try {
            return Optional.of(new Parsed(Long.parseLong(p[1]), p[2]));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private String sign(String body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            byte[] sig = mac.doFinal(body.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(sig).substring(0, 22);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
