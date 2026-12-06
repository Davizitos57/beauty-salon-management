package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.enums.AppointmentStatus;

import java.time.LocalDateTime;

public final class ReviewEligibility {

    private ReviewEligibility() {
    }

    public static boolean isEligible(Appointment appointment, LocalDateTime now) {
        AppointmentStatus status = appointment.getStatus();
        if (status == AppointmentStatus.CONCLUDED) {
            return true;
        }
        return status == AppointmentStatus.CONFIRMED
                && !AppointmentSchedule.lastEnd(appointment).isAfter(now);
    }

    public static boolean shouldRequestReview(Appointment appointment, LocalDateTime now) {
        return isEligible(appointment, now)
                && AppointmentSchedule.lastEnd(appointment).toLocalDate().equals(now.toLocalDate());
    }
}
