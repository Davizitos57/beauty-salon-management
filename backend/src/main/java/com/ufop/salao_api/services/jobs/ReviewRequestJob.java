package com.ufop.salao_api.services.jobs;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.repositories.AppointmentRepository;
import com.ufop.salao_api.services.ReviewRequestService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
public class ReviewRequestJob {

    private final AppointmentRepository repository;
    private final ReviewRequestService requestService;
    private final Clock clock;

    public ReviewRequestJob(AppointmentRepository repository, ReviewRequestService requestService, Clock clock) {
        this.repository = repository;
        this.requestService = requestService;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${app.review.fixed-delay:PT15M}", initialDelayString = "PT2M")
    public void sendReviewRequests() {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Appointment> candidates = repository.findReviewRequestCandidates(now.toLocalDate().atStartOfDay(), now);

        for (Appointment appointment : candidates) {
            try {
                requestService.requestIfEligible(appointment.getId(), now);
            } catch (RuntimeException e) {
                log.error("Falha ao pedir avaliação do agendamento {}", appointment.getReservationCode(), e);
            }
        }
    }
}
