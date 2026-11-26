package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.repositories.AppointmentRepository;
import com.ufop.salao_api.services.token.AppointmentTokenService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Envia o e-mail de lembrete com os botões de confirmar/cancelar.
 *
 * <p>Seleciona agendamentos {@code SCHEDULED}, ainda sem lembrete, cujo início está em
 * {@code (agora + 12h, agora + 24h]}:
 * <ul>
 *   <li>limite superior de 24h: o lembrete sai ~24h antes;</li>
 *   <li>limite inferior de 12h: o token (válido por 12h) sempre expira antes do
 *       atendimento. Também cobre agendamentos criados com menos de 24h de
 *       antecedência e execuções perdidas (servidor fora do ar).</li>
 * </ul>
 * {@code reminderSentAt} evita reenvio; se o envio falhar, tenta de novo na próxima execução.
 */
@Slf4j
@Component
public class AppointmentReminderJob {

    static final Duration REMIND_BEFORE = Duration.ofHours(24);

    private final AppointmentRepository repository;
    private final AppointmentNotificationService notificationService;
    private final Clock clock;

    public AppointmentReminderJob(AppointmentRepository repository,
                                  AppointmentNotificationService notificationService,
                                  Clock clock) {
        this.repository = repository;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${app.reminder.fixed-delay:PT15M}", initialDelayString = "PT1M")
    public void sendReminders() {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime from = now.plus(AppointmentTokenService.VALIDITY); // exclusivo
        LocalDateTime to = now.plus(REMIND_BEFORE);                      // inclusivo

        List<Appointment> candidates = repository.findByStatusAndReminderSentAtIsNullAndDateBetween(
                AppointmentStatus.SCHEDULED, from.toLocalDate(), to.toLocalDate());

        int sent = 0;
        for (Appointment appointment : candidates) {
            LocalDateTime start = LocalDateTime.of(appointment.getDate(), appointment.getStartDateTime());
            if (!start.isAfter(from) || start.isAfter(to)) {
                continue;
            }
            try {
                if (notificationService.sendReminder(appointment)) {
                    appointment.setReminderSentAt(now);
                    repository.save(appointment);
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
