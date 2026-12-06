package com.ufop.salao_api.controllers.payloads.question;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record QuestionAnswerRequest(
    @NotBlank(message = "A resposta é obrigatória")
    @Size(max = 255, message = "A resposta deve possuir até 255 caracteres")
    String resposta
) {
    public QuestionAnswerRequest {
        resposta = resposta == null ? null : resposta.strip();
    }
}