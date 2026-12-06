package com.ufop.salao_api.controllers.payloads.dashboard;

import com.ufop.salao_api.entities.enums.AppointmentStatus;

public record StatusCount(AppointmentStatus status, long count) {
}
