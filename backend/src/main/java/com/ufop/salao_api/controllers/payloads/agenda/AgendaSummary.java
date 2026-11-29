package com.ufop.salao_api.controllers.payloads.agenda;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.AppointmentItem;
import com.ufop.salao_api.entities.enums.AppointmentItemStatus;
import com.ufop.salao_api.entities.enums.AppointmentStatus;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public record AgendaSummary(
        long total,
        long scheduled,
        long pendingConfirmation,
        long confirmed,
        long concluded,
        long rescheduled,
        long canceled,
        BigDecimal expectedRevenue
) {

    private static final Set<AppointmentStatus> REVENUE_STATUSES =
            EnumSet.of(AppointmentStatus.CONFIRMED, AppointmentStatus.CONCLUDED);

    public static AgendaSummary of(List<Appointment> appointments) {
        BigDecimal revenue = appointments.stream()
                .filter(a -> REVENUE_STATUSES.contains(a.getStatus()))
                .flatMap(a -> a.getItems().stream())
                .filter(i -> i.getStatus() != AppointmentItemStatus.CANCELED)
                .map(AppointmentItem::getAppliedPrice)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long canceled = count(appointments, AppointmentStatus.DENIED);

        return new AgendaSummary(
                appointments.size() - canceled,
                count(appointments, AppointmentStatus.SCHEDULED),
                count(appointments, AppointmentStatus.PENDING_CONFIRMATION),
                count(appointments, AppointmentStatus.CONFIRMED),
                count(appointments, AppointmentStatus.CONCLUDED),
                count(appointments, AppointmentStatus.RESCHEDULED),
                canceled,
                revenue
        );
    }

    private static long count(List<Appointment> appointments, AppointmentStatus status) {
        return appointments.stream().filter(a -> a.getStatus() == status).count();
    }
}
