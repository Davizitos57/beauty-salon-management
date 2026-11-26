package com.ufop.salao_api.controllers.payloads.action;

import com.ufop.salao_api.entities.enums.AppointmentAction;
import com.ufop.salao_api.entities.enums.AppointmentStatus;

public record AppointmentActionResponse(
        AppointmentAction action,
        AppointmentStatus status,
        String reservationCode
) {
}
