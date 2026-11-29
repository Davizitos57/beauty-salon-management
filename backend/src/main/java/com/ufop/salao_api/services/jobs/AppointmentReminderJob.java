package com.ufop.salao_api.services.jobs;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.repositories.AppointmentRepository;
import com.ufop.salao_api.services.token.AppointmentTokenService;
import com.ufop.salao_api.services.AppointmentHistoryService;
import com.ufop.salao_api.services.AppointmentNotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Component
public class AppointmentReminderJob {

    static final Duration REMIND_BEFORE = Duration.ofHours(24);

    static final Set<AppointmentStatus> REMINDER_STATUSES =
            EnumSet.of(AppointmentStatus.SCHEDULED, AppointmentStatus.RESCHEDULED);

    private final AppointmentRepository repository;
    private final AppointmentNotificationService notificationService;
    private final AppointmentHistoryService historyService;
    private final Clock clock;

    public AppointmentReminderJob(AppointmentRepository repository,
                                  AppointmentNotificationService notificationService,
                                  AppointmentHistoryService historyService,
                                  Clock clock) {
        this.repository = repository;
        this.notificationService = notificationService;
        this.historyService = historyService;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${app.reminder.fixed-delay:PT15M}", initialDelayString = "PT1M")
    public void sendReminders() {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime from = now.plus(AppointmentTokenService.VALIDITY);
        LocalDateTime to = now.plus(REMIND_BEFORE);

        List<Appointment> candidates = repository.findReminderCandidates(REMINDER_STATUSES, from, to);

        int sent = 0;
        for (Appointment appointment : candidates) {
            try {
                if (notificationService.sendReminder(appointment)) {
                    AppointmentStatus previousStatus = appointment.getStatus();
                    appointment.setStatus(AppointmentStatus.PENDING_CONFIRMATION);
                    appointment.setReminderSentAt(now);
                    repository.save(appointment);
                    historyService.registrarMudancaStatus(appointment, previousStatus,
                            AppointmentStatus.PENDING_CONFIRMATION);
                    sent++;
                }
            } catch (RuntimeException e) {
                log.error("Falha ao enviar lembrete do agendamento {}", appointment.getReservationCode(), e);
            }
        }
        if (sent > 0) {
            log.info("{} lembrete(s) de agendamento enviado(s).", sent);
        }
    }
}
