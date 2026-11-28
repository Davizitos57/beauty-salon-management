package com.ufop.salao_api.services;

import com.ufop.salao_api.controllers.payloads.action.AppointmentActionPreviewResponse;
import com.ufop.salao_api.controllers.payloads.action.AppointmentActionResponse;
import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.enums.AppointmentAction;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.exception.AppointmentActionNotAllowedException;
import com.ufop.salao_api.exception.InvalidTokenException;
import com.ufop.salao_api.exception.InvalidTokenException.Reason;
import com.ufop.salao_api.repositories.AppointmentRepository;
import com.ufop.salao_api.services.token.AppointmentTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Optional;

import static com.ufop.salao_api.support.AppointmentFixtures.addItem;
import static com.ufop.salao_api.support.AppointmentFixtures.appointment;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AppointmentActionServiceTest {

    private final AppointmentTokenService tokenService = new AppointmentTokenService(
            "uma-chave-secreta-de-teste-com-mais-de-32-bytes",
            Clock.fixed(Instant.parse("2026-11-25T12:00:00Z"), ZoneId.of("America/Sao_Paulo")));
    private final AppointmentRepository repository = mock(AppointmentRepository.class);
    private final AppointmentService appointmentService = mock(AppointmentService.class);
    private final AppointmentActionService actionService =
            new AppointmentActionService(tokenService, repository, appointmentService);

    private Appointment appointment;

    @BeforeEach
    void setUp() {
        appointment = appointment(LocalDate.of(2026, 11, 26), LocalTime.of(14, 30));
        when(repository.findById(appointment.getId())).thenReturn(Optional.of(appointment));
        when(appointmentService.updateAppointment(any(), any())).thenAnswer(inv -> {
            appointment.setStatus(inv.getArgument(1));
            return appointment;
        });
    }

    private String token(AppointmentAction action) {
        return tokenService.generate(appointment, action).value();
    }

    @Test
    void previewNaoAlteraOStatus() {
        AppointmentActionPreviewResponse preview = actionService.preview(token(AppointmentAction.CONFIRM));

        assertThat(preview.action()).isEqualTo(AppointmentAction.CONFIRM);
        assertThat(preview.allowed()).isTrue();
        assertThat(preview.reservationCode()).isEqualTo("AGD-ABC234");
        verifyNoInteractions(appointmentService);
    }

    @Test
    void previewResumeTodosOsServicos() {
        addItem(appointment, "Escova", "Joana", LocalDateTime.of(2026, 11, 26, 15, 30), 45);

        AppointmentActionPreviewResponse preview = actionService.preview(token(AppointmentAction.CONFIRM));

        assertThat(preview.serviceName()).isEqualTo("Corte feminino, Escova");
        assertThat(preview.professionalName()).isEqualTo("Elisete, Joana");
        assertThat(preview.date()).isEqualTo(LocalDate.of(2026, 11, 26));
        assertThat(preview.startTime()).isEqualTo(LocalTime.of(14, 30));
        assertThat(preview.endTime()).isEqualTo(LocalTime.of(16, 15));
        assertThat(preview.items()).hasSize(2);
    }

    @Test
    void reagendarQualquerServicoInvalidaOToken() {
        addItem(appointment, "Escova", "Joana", LocalDateTime.of(2026, 11, 26, 15, 30), 45);
        String token = token(AppointmentAction.CONFIRM);
        appointment.getItems().get(1).setStartDateTime(LocalDateTime.of(2026, 11, 26, 17, 0));

        assertThatThrownBy(() -> actionService.execute(token))
                .isInstanceOf(InvalidTokenException.class)
                .extracting("reason").isEqualTo(Reason.STALE);
    }

    @Test
    void confirmarMudaParaConfirmed() {
        AppointmentActionResponse response = actionService.execute(token(AppointmentAction.CONFIRM));

        assertThat(response.status()).isEqualTo(AppointmentStatus.CONFIRMED);
        verify(appointmentService).updateAppointment(appointment.getId(), AppointmentStatus.CONFIRMED);
    }

    @Test
    void confirmaAgendamentoPendenteConfirmacao() {
        appointment.setStatus(AppointmentStatus.PENDING_CONFIRMATION);

        AppointmentActionResponse response = actionService.execute(token(AppointmentAction.CONFIRM));

        assertThat(response.status()).isEqualTo(AppointmentStatus.CONFIRMED);
        verify(appointmentService).updateAppointment(appointment.getId(), AppointmentStatus.CONFIRMED);
    }

    @Test
    void segundaConfirmacaoEhRejeitada() {
        String token = token(AppointmentAction.CONFIRM);
        actionService.execute(token);

        assertThatThrownBy(() -> actionService.execute(token))
                .isInstanceOf(AppointmentActionNotAllowedException.class);
        assertThat(actionService.preview(token).allowed()).isFalse();
    }

    @Test
    void cancelarAposConfirmarEhPermitido() {
        String cancel = token(AppointmentAction.CANCEL);
        actionService.execute(token(AppointmentAction.CONFIRM));

        AppointmentActionResponse response = actionService.execute(cancel);

        assertThat(response.status()).isEqualTo(AppointmentStatus.DENIED);
    }

    @Test
    void tokenDeAgendamentoReagendadoEhRejeitado() {
        String token = token(AppointmentAction.CONFIRM);
        appointment.getItems().get(0).setStartDateTime(LocalDateTime.of(2026, 11, 27, 14, 30));

        assertThatThrownBy(() -> actionService.execute(token))
                .isInstanceOf(InvalidTokenException.class)
                .extracting("reason").isEqualTo(Reason.STALE);
        verify(appointmentService, never()).updateAppointment(any(), any());
    }

    @Test
    void tokenDeAgendamentoInexistenteEhRejeitado() {
        String token = token(AppointmentAction.CANCEL);
        when(repository.findById(appointment.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> actionService.preview(token))
                .isInstanceOf(InvalidTokenException.class)
                .extracting("reason").isEqualTo(Reason.STALE);
    }
}
