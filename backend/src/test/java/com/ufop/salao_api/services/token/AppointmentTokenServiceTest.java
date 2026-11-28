package com.ufop.salao_api.services.token;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.enums.AppointmentAction;
import com.ufop.salao_api.exception.InvalidTokenException;
import com.ufop.salao_api.exception.InvalidTokenException.Reason;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Base64;

import static com.ufop.salao_api.support.AppointmentFixtures.appointment;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AppointmentTokenServiceTest {

    private static final String SECRET = "uma-chave-secreta-de-teste-com-mais-de-32-bytes";
    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final Instant NOW = Instant.parse("2026-11-25T12:00:00Z");

    private final AppointmentTokenService service = serviceAt(NOW);
    private final Appointment appointment = appointment(LocalDate.of(2026, 11, 26), LocalTime.of(14, 30));

    private static AppointmentTokenService serviceAt(Instant instant) {
        return new AppointmentTokenService(SECRET, Clock.fixed(instant, ZONE));
    }

    @Test
    void gerarEValidarTokenDevolveOPayloadOriginal() {
        AppointmentToken token = service.generate(appointment, AppointmentAction.CONFIRM);

        AppointmentTokenPayload payload = service.validate(token.value());

        assertThat(payload.appointmentId()).isEqualTo(appointment.getId());
        assertThat(payload.action()).isEqualTo(AppointmentAction.CONFIRM);
        assertThat(payload.expiresAt()).isEqualTo(NOW.plus(Duration.ofHours(12)));
        assertThat(token.expiresAt()).isEqualTo(payload.expiresAt());
        assertThat(payload.matches(appointment)).isTrue();
    }

    @Test
    void tokenEhSeguroParaUrl() {
        String token = service.generate(appointment, AppointmentAction.CANCEL).value();
        assertThat(token).matches("[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+");
    }

    @Test
    void tokenExpiraApos12Horas() {
        String token = service.generate(appointment, AppointmentAction.CONFIRM).value();

        assertThat(serviceAt(NOW.plus(Duration.ofHours(12)).minusSeconds(1)).validate(token)).isNotNull();
        assertThatThrownBy(() -> serviceAt(NOW.plus(Duration.ofHours(12))).validate(token))
                .isInstanceOf(InvalidTokenException.class)
                .extracting("reason").isEqualTo(Reason.EXPIRED);
    }

    @Test
    void trocarAAcaoNoPayloadInvalidaAAssinatura() {
        String token = service.generate(appointment, AppointmentAction.CONFIRM).value();
        String[] parts = token.split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
        String forged = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.replace("|CONFIRM|", "|CANCEL|").getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> service.validate(forged + "." + parts[1]))
                .isInstanceOf(InvalidTokenException.class)
                .extracting("reason").isEqualTo(Reason.BAD_SIGNATURE);
    }

    @Test
    void tokenAssinadoComOutraChaveEhRejeitado() {
        AppointmentTokenService other = new AppointmentTokenService(
                "outra-chave-secreta-tambem-com-mais-de-32-bytes", Clock.fixed(NOW, ZONE));
        String token = other.generate(appointment, AppointmentAction.CONFIRM).value();

        assertThatThrownBy(() -> service.validate(token))
                .isInstanceOf(InvalidTokenException.class)
                .extracting("reason").isEqualTo(Reason.BAD_SIGNATURE);
    }

    @Test
    void tokensMalformadosSaoRejeitados() {
        for (String bad : new String[]{null, "", "abc", "abc.", ".abc", "a.b.c", "abc.%%%"}) {
            assertThatThrownBy(() -> service.validate(bad))
                    .as("token %s", bad)
                    .isInstanceOf(InvalidTokenException.class)
                    .extracting("reason").isEqualTo(Reason.MALFORMED);
        }
    }

    @Test
    void reagendarFazOTokenDeixarDeCorresponder() {
        AppointmentTokenPayload payload = service.validate(
                service.generate(appointment, AppointmentAction.CONFIRM).value());

        appointment.getItems().get(0).setStartDateTime(LocalDateTime.of(2026, 11, 26, 16, 0));

        assertThat(payload.matches(appointment)).isFalse();
    }

    @Test
    void chaveCurtaNaoEhAceita() {
        assertThatThrownBy(() -> new AppointmentTokenService("curta", Clock.systemUTC()))
                .isInstanceOf(IllegalStateException.class);
    }
}
