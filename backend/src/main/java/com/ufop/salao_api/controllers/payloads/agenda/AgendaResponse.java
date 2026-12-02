package com.ufop.salao_api.controllers.payloads.agenda;

import com.ufop.salao_api.entities.enums.AppointmentStatus;

import java.time.LocalDate;
import java.util.List;

public record AgendaResponse(
        AgendaView view,
        LocalDate referenceDate,
        LocalDate startDate,
        LocalDate endDate,
        List<AppointmentStatus> statusFilter,
        AgendaSummary summary,
        List<AgendaDay> days
) {
}
