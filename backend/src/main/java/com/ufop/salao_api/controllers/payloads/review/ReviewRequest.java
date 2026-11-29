package com.ufop.salao_api.controllers.payloads.review;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewRequest(
        @NotBlank String token,
        @NotNull @Min(1) @Max(5) Integer nota,
        @Size(max = 1000) String comentario) {
}
