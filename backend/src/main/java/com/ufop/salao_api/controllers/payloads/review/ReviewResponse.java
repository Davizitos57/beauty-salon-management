package com.ufop.salao_api.controllers.payloads.review;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.Review;
import com.ufop.salao_api.services.AppointmentSchedule;

import java.time.LocalDate;
import java.util.UUID;

public record ReviewResponse(
        UUID id,
        String clientName,
        String serviceName,
        String professionalName,
        String reservationCode,
        Integer nota,
        String comentario,
        LocalDate dataPostagem
) {

    public static ReviewResponse from(Review review) {
        return from(review, review.getAppointment());
    }

    public static ReviewResponse from(Review review, Appointment appointment) {
        return new ReviewResponse(
                review.getId(),
                appointment.getClient().getName(),
                AppointmentSchedule.serviceNames(appointment),
                AppointmentSchedule.professionalNames(appointment),
                appointment.getReservationCode(),
                review.getNota(),
                review.getComentario(),
                review.getDataPostagem());
    }
}
