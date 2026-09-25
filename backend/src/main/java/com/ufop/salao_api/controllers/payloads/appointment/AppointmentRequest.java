package com.ufop.salao_api.controllers.payloads.appointment;

import com.ufop.salao_api.entities.Client;
import com.ufop.salao_api.entities.Professional;

import java.time.LocalDateTime;

public record AppointmentRequest(
        String serviceId,
        Client client,
        Professional professional,
        LocalDateTime startTime,
        String observations
    ) {
}
