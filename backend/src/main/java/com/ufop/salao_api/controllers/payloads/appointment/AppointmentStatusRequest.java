package com.ufop.salao_api.controllers.payloads.appointment;

import com.ufop.salao_api.entities.enums.AppointmentStatus;

public record AppointmentStatusRequest(AppointmentStatus status) {
    
}
