package com.ufop.salao_api.controllers.payloads.businesshours;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record BusinessHoursResponse(DayOfWeek dayOfWeek, boolean open, LocalTime startTime, LocalTime endTime) {
}