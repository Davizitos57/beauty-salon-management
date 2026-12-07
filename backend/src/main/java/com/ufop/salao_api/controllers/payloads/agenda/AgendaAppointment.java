package com.ufop.salao_api.controllers.payloads.agenda;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.AppointmentItem;
import com.ufop.salao_api.entities.enums.AppointmentItemStatus;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.services.AppointmentSchedule;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

public record AgendaAppointment(
        UUID id,
        String reservationCode,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        Integer durationMinutes,
        AppointmentStatus status,
        BigDecimal totalPrice,
        String generalObservation,
        Client client,
        String serviceNames,
        String professionalNames,
        List<Item> items,
        /** Só na visão da profissional: há serviços de colegas neste agendamento. */
        boolean shared
) {

    public record Client(UUID id, String name, String cellphoneNumber, String email) {
    }

    public record Item(
            UUID id,
            UUID serviceId,
            String serviceName,
            UUID professionalId,
            String professionalName,
            LocalDateTime startDateTime,
            LocalDateTime endDateTime,
            Integer durationMinutes,
            BigDecimal appliedPrice,
            AppointmentItemStatus status,
            String observation
    ) {
        static Item from(AppointmentItem item) {
            return new Item(
                    item.getId(),
                    item.getService() == null ? null : item.getService().getId(),
                    item.getService() == null ? null : item.getService().getName(),
                    item.getProfessional() == null ? null : item.getProfessional().getId(),
                    item.getProfessional() == null ? null : item.getProfessional().getName(),
                    item.getStartDateTime(),
                    item.getEndDateTime(),
                    item.getPlannedDuration(),
                    item.getAppliedPrice(),
                    item.getStatus(),
                    item.getObservation()
            );
        }
    }

    public static AgendaAppointment from(Appointment a) {
        return from(a, false);
    }

    public static AgendaAppointment from(Appointment a, boolean shared) {
        List<Item> items = AppointmentSchedule.sortedItems(a).stream().map(Item::from).toList();

        BigDecimal totalPrice = items.stream()
                .filter(i -> i.status() != AppointmentItemStatus.CANCELED)
                .map(Item::appliedPrice)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Client client = a.getClient() == null ? null : new Client(
                a.getClient().getId(),
                a.getClient().getName(),
                a.getClient().getCellphoneNumber(),
                a.getClient().getEmail());

        return new AgendaAppointment(
                a.getId(),
                a.getReservationCode(),
                AppointmentSchedule.firstStart(a).toLocalDate(),
                AppointmentSchedule.firstStart(a).toLocalTime(),
                AppointmentSchedule.lastEnd(a).toLocalTime(),
                items.stream().map(Item::durationMinutes).filter(Objects::nonNull)
                        .reduce(Integer::sum).orElse(null),
                a.getStatus(),
                totalPrice,
                a.getGeneralObservation(),
                client,
                joinDistinct(items.stream().map(Item::serviceName).toList()),
                joinDistinct(items.stream().map(Item::professionalName).toList()),
                items,
                shared
        );
    }

    private static String joinDistinct(List<String> names) {
        return names.stream().filter(Objects::nonNull).distinct().collect(Collectors.joining(", "));
    }
}
