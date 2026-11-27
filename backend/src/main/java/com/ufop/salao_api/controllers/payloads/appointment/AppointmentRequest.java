package com.ufop.salao_api.controllers.payloads.appointment;

import com.ufop.salao_api.entities.Client;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record AppointmentRequest(
    @NotNull @Valid Client client,
    String observations,
    @NotEmpty List<@NotNull @Valid AppointmentItemRequest> items
) {}