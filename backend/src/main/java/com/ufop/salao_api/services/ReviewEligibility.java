package com.ufop.salao_api.services;

import java.time.LocalDateTime;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.enums.AppointmentStatus;

public final class ReviewEligibility {

    private ReviewEligibility() {
    }

    public static boolean isEligible(Appointment appointment, LocalDateTime now) {
        return appointment.getStatus() == AppointmentStatus.CONCLUDED;
    }

    public static boolean shouldRequestReview(Appointment appointment, LocalDateTime now) {
        return isEligible(appointment, now)
                && AppointmentSchedule.lastEnd(appointment).toLocalDate().equals(now.toLocalDate());
    }
}
