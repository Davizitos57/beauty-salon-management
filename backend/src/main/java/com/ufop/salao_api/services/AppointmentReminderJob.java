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
 * <p>Seleciona agendamentos {@code SCHEDULED}, ainda sem lembrete, cujo primeiro serviço começa em
 * {@code (agora + 12h, agora + 24h]}:
 * <ul>
 *   <li>limite superior de 24h: o lembrete sai ~24h antes;</li>
 *   <li>limite inferior de 12h: o token (válido por 12h) sempre expira antes do
 *       atendimento. Também cobre agendamentos criados com menos de 24h de
 *       antecedência e execuções perdidas (servidor fora do ar).</li>
 * </ul>
 * {@code reminderSentAt} evita reenvio; se o envio falhar, tenta de novo na próxima execução.
 *
 * <p>Quando o envio dá certo, o agendamento passa de {@code SCHEDULED} para
 * {@code PENDING_CONFIRMATION} (aguardando a resposta do cliente) e a mudança é
 * registrada no histórico.
 */
@Slf4j
@Component
public class AppointmentReminderJob {

    static final Duration REMIND_BEFORE = Duration.ofHours(24);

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
        LocalDateTime from = now.plus(AppointmentTokenService.VALIDITY); // exclusivo
        LocalDateTime to = now.plus(REMIND_BEFORE);                      // inclusivo

        List<Appointment> candidates = repository.findReminderCandidates(AppointmentStatus.SCHEDULED, from, to);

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
