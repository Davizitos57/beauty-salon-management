package com.ufop.salao_api.controllers.payloads.question;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record QuestionRequest(
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 120, message = "O nome deve possuir até 120 caracteres")
        String name,

        @NotBlank(message = "O telefone é obrigatório")
        @Pattern(regexp = "^(?:\\([0-9]{2}\\)|[0-9]{2}) ?[0-9]{4,5}-?[0-9]{4}$", message = "Informe um telefone válido com DDD")
        String cellphoneNumber,

        @Email(message = "Informe um e-mail válido")
        @Size(max = 150, message = "O e-mail deve possuir até 150 caracteres")
        String email,

        @NotBlank(message = "A dúvida é obrigatória")
        @Size(max = 255, message = "A dúvida deve possuir até 255 caracteres")
        String pergunta
    ) {

    public QuestionRequest {
        name = name == null ? null : name.strip();
        cellphoneNumber = cellphoneNumber == null ? null : cellphoneNumber.strip();
        email = email == null || email.isBlank() ? null : email.strip();
        pergunta = pergunta == null ? null : pergunta.strip();
    }
}
