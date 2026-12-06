package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.repositories.AppointmentRepository;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static com.ufop.salao_api.support.AppointmentFixtures.appointment;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.ufop.salao_api.services.jobs.AppointmentReminderJob;

class AppointmentReminderJobTest {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    // "agora" = 25/11/2026 20:00 no horário de Brasília
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 25, 20, 0);

    private final AppointmentRepository repository = mock(AppointmentRepository.class);
    private final AppointmentNotificationService notificationService = mock(AppointmentNotificationService.class);
    private final AppointmentHistoryService historyService = mock(AppointmentHistoryService.class);
    private final AppointmentReminderJob job = new AppointmentReminderJob(repository, notificationService, historyService,
            Clock.fixed(NOW.atZone(ZONE).toInstant(), ZONE));

    private Appointment at(LocalDateTime start) {
        return appointment(start.toLocalDate(), start.toLocalTime());
    }

    @Test
    void buscaAgendamentosCujoPrimeiroServicoComecaEntre12hE24h() {
        // A janela (agora + 12h, agora + 24h] é aplicada na consulta, sobre o primeiro serviço.
        Appointment in20h = at(NOW.plusHours(20));
        Appointment in24h = at(NOW.plusHours(24));
        when(repository.findReminderCandidates(Set.of(AppointmentStatus.SCHEDULED, AppointmentStatus.RESCHEDULED),
            NOW.plusHours(12), NOW.plusHours(24))).thenReturn(List.of(in20h, in24h));
        when(notificationService.sendReminder(any())).thenReturn(true);

        job.sendReminders();

        verify(notificationService).sendReminder(in20h);
        verify(notificationService).sendReminder(in24h);
        assertThat(in20h.getReminderSentAt()).isEqualTo(NOW);
        assertThat(in24h.getReminderSentAt()).isEqualTo(NOW);
        verify(repository, times(2)).save(any());
    }

    @Test
    void naoMarcaComoEnviadoQuandoOEnvioFalha() {
        Appointment in20h = at(NOW.plusHours(20));
        when(repository.findReminderCandidates(any(), any(), any()))
                .thenReturn(List.of(in20h));
        when(notificationService.sendReminder(in20h)).thenReturn(false);

        job.sendReminders();

        assertThat(in20h.getReminderSentAt()).isNull();
        verify(repository, never()).save(any());
    }

    @Test
    void excecaoEmUmAgendamentoNaoInterrompeOsDemais() {
        Appointment a = at(NOW.plusHours(18));
        Appointment b = at(NOW.plusHours(19));
        when(repository.findReminderCandidates(any(), any(), any()))
                .thenReturn(List.of(a, b));
        when(notificationService.sendReminder(a)).thenThrow(new RuntimeException("falha"));
        when(notificationService.sendReminder(b)).thenReturn(true);

        job.sendReminders();

        assertThat(b.getReminderSentAt()).isEqualTo(NOW);
        assertThat(a.getStatus()).isEqualTo(AppointmentStatus.SCHEDULED);
        assertThat(b.getStatus()).isEqualTo(AppointmentStatus.PENDING_CONFIRMATION);
    }

    @Test
    void lembreteEnviadoMudaStatusParaPendenteConfirmacao() {
        Appointment in20h = at(NOW.plusHours(20));
        when(repository.findReminderCandidates(any(), any(), any()))
                .thenReturn(List.of(in20h));
        when(notificationService.sendReminder(in20h)).thenReturn(true);

        job.sendReminders();

        assertThat(in20h.getStatus()).isEqualTo(AppointmentStatus.PENDING_CONFIRMATION);
        assertThat(in20h.getReminderSentAt()).isEqualTo(NOW);
        verify(repository).save(in20h);
        verify(historyService).registrarMudancaStatus(in20h, AppointmentStatus.SCHEDULED,
                AppointmentStatus.PENDING_CONFIRMATION);
    }

    @Test
    void falhaNoEnvioMantemStatusAgendado() {
        Appointment in20h = at(NOW.plusHours(20));
        when(repository.findReminderCandidates(any(), any(), any()))
                .thenReturn(List.of(in20h));
        when(notificationService.sendReminder(in20h)).thenReturn(false);

        job.sendReminders();

        assertThat(in20h.getStatus()).isEqualTo(AppointmentStatus.SCHEDULED);
        verify(historyService, never()).registrarMudancaStatus(any(), any(), any());
    }
}
