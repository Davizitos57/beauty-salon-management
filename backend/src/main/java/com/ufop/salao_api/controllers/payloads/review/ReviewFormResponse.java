package com.ufop.salao_api.controllers.payloads.review;

import com.ufop.salao_api.controllers.payloads.action.AppointmentActionPreviewResponse;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record ReviewFormResponse(
        boolean allowed,
        boolean alreadyReviewed,
        String reservationCode,
        String clientName,
        String serviceName,
        String professionalName,
        LocalDate date,
        LocalTime startTime,
        List<AppointmentActionPreviewResponse.Item> items
) {
}
