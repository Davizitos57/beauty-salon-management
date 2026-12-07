package com.ufop.salao_api.controllers.payloads.businesshours;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

public record BusinessHoursUpdateRequest(
    @NotNull
    @Size(min = 7, max = 7)
    List<@NotNull @Valid Day> days) {

    public record Day(@NotNull DayOfWeek dayOfWeek, @NotNull Boolean open, LocalTime startTime, LocalTime endTime) {
    }
}