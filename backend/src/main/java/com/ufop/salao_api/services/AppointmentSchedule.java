package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.enums.AppointmentItemStatus;
import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.AppointmentItem;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Horários derivados dos itens de um agendamento.
 *
 * <p>Um agendamento pode ter vários serviços; o horário de referência
 * (lembrete, expiração do link etc.) é o início do primeiro item.
 */
public final class AppointmentSchedule {

    private AppointmentSchedule() {
    }

    /** Itens ordenados pelo horário de início. */
    public static List<AppointmentItem> sortedItems(Appointment appointment) {
        return sortedItems(appointment.getItems());
    }

    public static List<AppointmentItem> sortedItems(List<AppointmentItem> items) {
        if (items == null || items.isEmpty()) {
            throw new IllegalStateException("O agendamento não possui serviços associados");
        }
        return items.stream()
                .sorted(Comparator.comparing(AppointmentItem::getStartDateTime))
                .toList();
    }

    /** Itens não cancelados; se todos foram cancelados, devolve todos. */
    public static List<AppointmentItem> activeItems(Appointment appointment) {
        List<AppointmentItem> active = appointment.getItems().stream()
                .filter(item -> item.getStatus() != AppointmentItemStatus.CANCELED)
                .toList();
        return sortedItems(active.isEmpty() ? appointment.getItems() : active);
    }

    /** Início do primeiro serviço do agendamento. */
    public static LocalDateTime firstStart(Appointment appointment) {
        return sortedItems(appointment).get(0).getStartDateTime();
    }

    /** Término do último serviço do agendamento. */
    public static LocalDateTime lastEnd(Appointment appointment) {
        return appointment.getItems().stream()
                .map(AppointmentItem::getEndDateTime)
                .max(Comparator.naturalOrder())
                .orElseThrow(() -> new IllegalStateException("O agendamento não possui serviços associados"));
    }

    /**
     * Horários de início de todos os itens, ordenados (ex.: "2026-11-26T14:30,2026-11-26T15:30").
     * Muda sempre que qualquer serviço é reagendado.
     */
    public static String fingerprint(Appointment appointment) {
        return sortedItems(appointment).stream()
                .map(item -> item.getStartDateTime().toString())
                .collect(Collectors.joining(","));
    }

    public static String serviceNames(Appointment appointment) {
        return activeItems(appointment).stream()
                .map(item -> item.getService().getName())
                .distinct()
                .collect(Collectors.joining(", "));
    }

    public static String professionalNames(Appointment appointment) {
        return activeItems(appointment).stream()
                .map(item -> item.getProfessional().getName())
                .distinct()
                .collect(Collectors.joining(", "));
    }
}
