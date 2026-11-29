package com.ufop.salao_api.services.token;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.enums.AppointmentAction;
import com.ufop.salao_api.exception.InvalidTokenException;
import com.ufop.salao_api.exception.InvalidTokenException.Reason;
import com.ufop.salao_api.services.AppointmentSchedule;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Component
public class AppointmentTokenService {

    public static final Duration VALIDITY = Duration.ofHours(12);

    private static final String VERSION = "v1";
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final int MIN_SECRET_BYTES = 32;
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final SecretKeySpec key;
    private final Clock clock;

    public AppointmentTokenService(
            @Value("${app.security.appointment-token-secret}") String secret,
            Clock clock) {
        byte[] secretBytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "app.security.appointment-token-secret deve ter pelo menos " + MIN_SECRET_BYTES + " bytes");
        }
        this.key = new SecretKeySpec(secretBytes, HMAC_ALGORITHM);
        this.clock = clock;
    }

    public AppointmentToken generate(Appointment appointment, AppointmentAction action) {
        return generate(appointment, action, VALIDITY);
    }

    public AppointmentToken generate(Appointment appointment, AppointmentAction action, Duration validity) {
        if (appointment.getId() == null) {
            throw new IllegalArgumentException("O agendamento precisa estar salvo para gerar um token");
        }
        Instant expiresAt = clock.instant().plus(validity);

        String payload = String.join("|",
                VERSION,
                appointment.getId().toString(),
                action.name(),
                Long.toString(expiresAt.getEpochSecond()),
                scheduleFingerprint(appointment));

        String encodedPayload = ENCODER.encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        String signature = ENCODER.encodeToString(sign(encodedPayload));

        return new AppointmentToken(encodedPayload + "." + signature, Instant.ofEpochSecond(expiresAt.getEpochSecond()));
    }

    public AppointmentTokenPayload validate(String token) {
        if (token == null || token.isBlank()) {
            throw malformed();
        }

        int dot = token.indexOf('.');
        if (dot <= 0 || dot != token.lastIndexOf('.') || dot == token.length() - 1) {
            throw malformed();
        }
        String encodedPayload = token.substring(0, dot);
        String encodedSignature = token.substring(dot + 1);

        byte[] providedSignature;
        try {
            providedSignature = DECODER.decode(encodedSignature);
        } catch (IllegalArgumentException e) {
            throw malformed();
        }

        if (!MessageDigest.isEqual(sign(encodedPayload), providedSignature)) {
            throw new InvalidTokenException(Reason.BAD_SIGNATURE, "Link inválido.");
        }

        AppointmentTokenPayload payload = parse(encodedPayload);

        if (!clock.instant().isBefore(payload.expiresAt())) {
            throw new InvalidTokenException(Reason.EXPIRED,
                    "Este link expirou. Entre em contato com o salão informando o código da reserva.");
        }
        return payload;
    }

    static String scheduleFingerprint(Appointment appointment) {
        return AppointmentSchedule.fingerprint(appointment);
    }

    private AppointmentTokenPayload parse(String encodedPayload) {
        try {
            String payload = new String(DECODER.decode(encodedPayload), StandardCharsets.UTF_8);
            String[] parts = payload.split("\\|", -1);
            if (parts.length != 5 || !VERSION.equals(parts[0])) {
                throw malformed();
            }
            return new AppointmentTokenPayload(
                    UUID.fromString(parts[1]),
                    AppointmentAction.valueOf(parts[2]),
                    Instant.ofEpochSecond(Long.parseLong(parts[3])),
                    parts[4]);
        } catch (IllegalArgumentException e) {
            throw malformed();
        }
    }

    private byte[] sign(String data) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(key);
            return mac.doFinal(data.getBytes(StandardCharsets.US_ASCII));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao calcular HMAC", e);
        }
    }

    private static InvalidTokenException malformed() {
        return new InvalidTokenException(Reason.MALFORMED, "Link inválido.");
    }
}
