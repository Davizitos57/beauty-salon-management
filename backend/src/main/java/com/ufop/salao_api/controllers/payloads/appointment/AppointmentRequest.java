package com.ufop.salao_api.controllers.payloads.appointment;

import com.ufop.salao_api.entities.Client;
import com.ufop.salao_api.entities.Professional;

import java.time.LocalDate;
import java.time.LocalTime;

public record AppointmentRequest(
        String serviceId,
        Client client,
        Professional professional,
        LocalDate date,
        LocalTime startTime,
        String observations
) {
}
