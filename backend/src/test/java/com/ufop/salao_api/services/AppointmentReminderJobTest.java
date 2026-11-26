package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.repositories.AppointmentRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import static com.ufop.salao_api.support.AppointmentFixtures.appointment;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AppointmentReminderJobTest {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    // "agora" = 25/11/2026 20:00 no horário de Brasília
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 25, 20, 0);

    private final AppointmentRepository repository = mock(AppointmentRepository.class);
    private final AppointmentNotificationService notificationService = mock(AppointmentNotificationService.class);
    private final AppointmentReminderJob job = new AppointmentReminderJob(repository, notificationService,
            Clock.fixed(NOW.atZone(ZONE).toInstant(), ZONE));

    private Appointment at(LocalDateTime start) {
        return appointment(start.toLocalDate(), start.toLocalTime());
    }

    @Test
    void enviaSomenteParaAgendamentosEntre12hE24h() {
        Appointment in20h = at(NOW.plusHours(20));
        Appointment in24h = at(NOW.plusHours(24));
        Appointment in12h = at(NOW.plusHours(12));       // token expiraria junto com o início
        Appointment in25h = at(NOW.plusHours(25));
        when(repository.findByStatusAndReminderSentAtIsNullAndDateBetween(
                AppointmentStatus.SCHEDULED, LocalDate.of(2026, 11, 26), LocalDate.of(2026, 11, 26)))
                .thenReturn(List.of(in20h, in24h, in12h, in25h));
        when(notificationService.sendReminder(any())).thenReturn(true);

        job.sendReminders();

        verify(notificationService).sendReminder(in20h);
        verify(notificationService).sendReminder(in24h);
        verify(notificationService, never()).sendReminder(in12h);
        verify(notificationService, never()).sendReminder(in25h);
        assertThat(in20h.getReminderSentAt()).isEqualTo(NOW);
        assertThat(in12h.getReminderSentAt()).isNull();
        verify(repository, times(2)).save(any());
    }

    @Test
    void naoMarcaComoEnviadoQuandoOEnvioFalha() {
        Appointment in20h = at(NOW.plusHours(20));
        when(repository.findByStatusAndReminderSentAtIsNullAndDateBetween(any(), any(), any()))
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
        when(repository.findByStatusAndReminderSentAtIsNullAndDateBetween(any(), any(), any()))
                .thenReturn(List.of(a, b));
        when(notificationService.sendReminder(a)).thenThrow(new RuntimeException("falha"));
        when(notificationService.sendReminder(b)).thenReturn(true);

        job.sendReminders();

        assertThat(b.getReminderSentAt()).isEqualTo(NOW);
    }
}
