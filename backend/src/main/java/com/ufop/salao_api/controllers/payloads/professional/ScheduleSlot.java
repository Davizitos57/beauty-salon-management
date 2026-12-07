package com.ufop.salao_api.controllers.payloads.professional;

import com.ufop.salao_api.entities.Schedule;
import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

public record ScheduleSlot(
        @NotNull DayOfWeek dayOfWeek,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime,
        boolean blocked
) {
    public static List<ScheduleSlot> from(List<Schedule> schedules) {
        return schedules.stream()
                .filter(Schedule::isActive)
                .filter(s -> s.getDayOfWeek() != null && s.getStartTime() != null && s.getEndTime() != null)
                .sorted(Comparator.comparing(Schedule::getDayOfWeek).thenComparing(Schedule::getStartTime))
                .map(s -> new ScheduleSlot(s.getDayOfWeek(), s.getStartTime(), s.getEndTime(), s.isBlocked()))
                .toList();
    }
}
