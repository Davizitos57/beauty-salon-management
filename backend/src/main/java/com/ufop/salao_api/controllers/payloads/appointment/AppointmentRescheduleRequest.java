package com.ufop.salao_api.controllers.payloads.appointment;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AppointmentRescheduleRequest(
    @NotNull LocalDate date,
    @NotNull LocalTime startTime,
    @Size(max = 500) String reason
) {}
