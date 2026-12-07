package com.ufop.salao_api.controllers.payloads.appointment;

import com.ufop.salao_api.entities.AppointmentHistory;
import com.ufop.salao_api.entities.enums.AppointmentHistoryType;
import com.ufop.salao_api.entities.enums.AppointmentStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Histórico sem o agendamento embutido, que traria os serviços das colegas. */
public record HistoryEntry(
        AppointmentHistoryType type,
        AppointmentStatus previousStatus,
        AppointmentStatus newStatus,
        LocalDate previousDate,
        LocalTime previousTime,
        LocalDate newDate,
        LocalTime newTime,
        String descricao,
        LocalDateTime changedAt
) {
    public static HistoryEntry from(AppointmentHistory h) {
        return new HistoryEntry(h.getType(), h.getPreviousStatus(), h.getNewStatus(), h.getPreviousDate(),
                h.getPreviousTime(), h.getNewDate(), h.getNewTime(), h.getDescricao(), h.getChangedAt());
    }
}
