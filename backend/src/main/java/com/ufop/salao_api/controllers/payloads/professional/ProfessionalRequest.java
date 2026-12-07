package com.ufop.salao_api.controllers.payloads.professional;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/** Cadastro e edição pelo admin. Não há campo de senha de propósito. */
public record ProfessionalRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank String cellphoneNumber,
        @NotNull List<@NotNull UUID> serviceIds,
        boolean admin
) {
}
