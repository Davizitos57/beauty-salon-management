package com.ufop.salao_api.controllers.payloads.question;

import java.util.UUID;

import com.ufop.salao_api.entities.enums.QuestionStatus;

public record QuestionCreatedResponse(UUID id, QuestionStatus status) {
    
}
