package com.ufop.salao_api.controllers.payloads.review;

import java.time.LocalDate;
import java.util.UUID;

public record PublicReviewResponse(UUID id, String clientName, String serviceName, Integer nota, String comentario, LocalDate dataPostagem, boolean demo) {
}