package com.ufop.salao_api.controllers.payloads.appointment;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public record AvailabilityResponse(
        LocalDate date,
        UUID serviceId,
        Integer durationMinutes,
        List<LocalTime> availableTimes
) {
}
