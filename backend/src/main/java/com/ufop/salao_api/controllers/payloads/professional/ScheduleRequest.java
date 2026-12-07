package com.ufop.salao_api.controllers.payloads.professional;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record ScheduleRequest(@NotNull List<@NotNull @Valid ScheduleSlot> slots) {
}
