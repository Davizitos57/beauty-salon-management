package com.ufop.salao_api.controllers.payloads.action;

import com.ufop.salao_api.entities.enums.AppointmentAction;
import com.ufop.salao_api.entities.enums.AppointmentStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Dados exibidos pela rota do React antes de o usuário confirmar a ação.
 *
 * @param allowed {@code false} quando o status atual não permite a ação
 *                (ex.: já confirmado ou já cancelado)
 */
public record AppointmentActionPreviewResponse(
        AppointmentAction action,
        boolean allowed,
        AppointmentStatus status,
        String reservationCode,
        String clientName,
        String serviceName,
        String professionalName,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        Instant expiresAt
) {
}
