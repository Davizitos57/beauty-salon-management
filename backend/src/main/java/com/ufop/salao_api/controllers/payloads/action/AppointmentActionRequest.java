package com.ufop.salao_api.controllers.payloads.action;

import jakarta.validation.constraints.NotBlank;

public record AppointmentActionRequest(@NotBlank String token) {
}
