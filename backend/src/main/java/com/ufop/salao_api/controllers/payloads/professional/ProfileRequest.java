package com.ufop.salao_api.controllers.payloads.professional;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Dados que a própria pessoa pode alterar. */
public record ProfileRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank String cellphoneNumber
) {
}
