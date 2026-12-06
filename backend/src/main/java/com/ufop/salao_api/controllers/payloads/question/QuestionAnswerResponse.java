package com.ufop.salao_api.controllers.payloads.question;

import com.ufop.salao_api.entities.enums.QuestionStatus;
import com.ufop.salao_api.entities.enums.QuestionNotificationStatus;

import java.time.LocalDate;
import java.util.UUID;

public record QuestionAnswerResponse(UUID id, String resposta, QuestionStatus status, LocalDate dataResposta, String contactPhone, QuestionNotificationStatus notificationStatus) {

}