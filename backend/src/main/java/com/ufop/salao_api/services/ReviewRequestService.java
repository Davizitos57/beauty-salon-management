package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.repositories.AppointmentRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class ReviewRequestService {

    private final AppointmentNotificationService notificationService;
    private final AppointmentRepository repository;

    public ReviewRequestService(AppointmentNotificationService notificationService, AppointmentRepository repository) {
        this.notificationService = notificationService;
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void requestIfEligible(UUID appointmentId, LocalDateTime now) {

        Appointment appointment = repository.lockById(appointmentId)
                .orElse(null);

        if (appointment == null || appointment.getReviewRequestSentAt() != null || !ReviewEligibility.shouldRequestReview(appointment, now)) {
            return;
        }
        if (notificationService.sendReviewRequest(appointment)) {
            appointment.setReviewRequestSentAt(now);
            repository.save(appointment);
        }
    }
}