package com.ufop.salao_api.controllers.payloads.question;

import java.util.UUID;

public record QuestionRequest(UUID clientId,String pergunta) {}