package com.ufop.salao_api.controllers.payloads.review;

import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ReviewRequest(@NotNull UUID appointmentId, @NotNull @Min(1) @Max(5) Integer nota, @NotBlank String comentario) {
}