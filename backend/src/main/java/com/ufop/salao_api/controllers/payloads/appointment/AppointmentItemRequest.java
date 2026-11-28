package com.ufop.salao_api.controllers.payloads.appointment;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AppointmentItemRequest(

    @NotNull
    UUID serviceId,

    @NotNull
    UUID professionalId,

    @NotNull
    LocalDate date,

    @NotNull
    LocalTime startTime,

    @Size(max = 1000)
    String observation

) {}
