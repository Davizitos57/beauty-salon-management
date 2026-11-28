package com.ufop.salao_api.controllers.payloads.action;

import com.ufop.salao_api.entities.enums.AppointmentAction;
import com.ufop.salao_api.entities.enums.AppointmentStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Dados exibidos pela rota do React antes de o usuário confirmar a ação.
 *
 * <p>{@code serviceName}, {@code professionalName}, {@code date}, {@code startTime} e
 * {@code endTime} resumem o agendamento inteiro (nomes separados por vírgula, início do
 * primeiro serviço e término do último); o detalhe de cada serviço está em {@code items}.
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
        List<Item> items,
        Instant expiresAt
) {

    public record Item(
            String serviceName,
            String professionalName,
            LocalDateTime startDateTime,
            LocalDateTime endDateTime
    ) {
    }
}
