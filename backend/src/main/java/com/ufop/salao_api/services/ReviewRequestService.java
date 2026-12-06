package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.repositories.AppointmentRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class ReviewRequestService {

    private final AppointmentNotificationService notificationService;
    private final AppointmentRepository repository;

    public ReviewRequestService(AppointmentNotificationService notificationService,
                                AppointmentRepository repository) {
        this.notificationService = notificationService;
        this.repository = repository;
    }

    public void requestIfEligible(Appointment appointment, LocalDateTime now) {
        if (appointment.getReviewRequestSentAt() != null
                || !ReviewEligibility.shouldRequestReview(appointment, now)) {
            return;
        }
        if (notificationService.sendReviewRequest(appointment)) {
            appointment.setReviewRequestSentAt(now);
            repository.save(appointment);
        }
    }
}
