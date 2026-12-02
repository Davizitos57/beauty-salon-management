package com.ufop.salao_api.services.token;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.enums.AppointmentAction;

import java.time.Instant;
import java.util.UUID;

/**
 * Conteúdo de um token cuja assinatura e validade já foram verificadas.
 *
 * @param scheduleFingerprint inícios de todos os serviços no momento da emissão
 *                            (ex.: "2026-11-26T14:30,2026-11-26T15:30"). Se algum
 *                            serviço for reagendado, o token deixa de corresponder.
 */
public record AppointmentTokenPayload(
        UUID appointmentId,
        AppointmentAction action,
        Instant expiresAt,
        String scheduleFingerprint
) {

    public boolean matches(Appointment appointment) {
        return appointment != null
                && appointmentId.equals(appointment.getId())
                && scheduleFingerprint.equals(AppointmentTokenService.scheduleFingerprint(appointment));
    }
}
