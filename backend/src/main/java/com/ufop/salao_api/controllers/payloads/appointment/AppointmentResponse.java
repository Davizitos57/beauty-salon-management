package com.ufop.salao_api.controllers.payloads.appointment;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.entities.enums.AppointmentItemStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record AppointmentResponse(
    UUID id,
    String reservationCode,
    ClientSummary client,
    AppointmentStatus status,
    String generalObservation,
    LocalDateTime createdAt,
    List<ItemSummary> items,
    BigDecimal totalPrice
) {

    public static AppointmentResponse from(Appointment appointment) {

        List<ItemSummary> items = appointment.getItems()
            .stream()
            .map(item -> new ItemSummary(
                item.getId(),
                item.getService().getId(),
                item.getService().getName(),
                item.getProfessional().getId(),
                item.getProfessional().getName(),
                item.getStartDateTime(),
                item.getEndDateTime(),
                item.getPlannedDuration(),
                item.getAppliedPrice(),
                item.getStatus(),
                item.getObservation()
            ))
            .toList();

        BigDecimal totalPrice = items.stream()
            .map(ItemSummary::appliedPrice)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new AppointmentResponse(
            appointment.getId(),
            appointment.getReservationCode(),
            new ClientSummary(
                appointment.getClient().getId(),
                appointment.getClient().getName(),
                appointment.getClient().getCellphoneNumber(),
                appointment.getClient().getEmail()
            ),
            appointment.getStatus(),
            appointment.getGeneralObservation(),
            appointment.getCreatedAt(),
            items,
            totalPrice
        );
    }

    public record ClientSummary(
        UUID id,
        String name,
        String cellphoneNumber,
        String email
    ) {}

    public record ItemSummary(
        UUID id,
        UUID serviceId,
        String serviceName,
        UUID professionalId,
        String professionalName,
        LocalDateTime startDateTime,
        LocalDateTime endDateTime,
        Integer plannedDuration,
        BigDecimal appliedPrice,
        AppointmentItemStatus status,
        String observation
    ) {}
}