package com.ufop.salao_api.services;

import com.ufop.salao_api.controllers.payloads.action.AppointmentActionPreviewResponse;
import com.ufop.salao_api.controllers.payloads.action.AppointmentActionResponse;
import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.exception.AppointmentActionNotAllowedException;
import com.ufop.salao_api.exception.InvalidTokenException;
import com.ufop.salao_api.exception.InvalidTokenException.Reason;
import com.ufop.salao_api.repositories.AppointmentRepository;
import com.ufop.salao_api.services.token.AppointmentTokenPayload;
import com.ufop.salao_api.services.token.AppointmentTokenService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Executa as ações vindas dos botões do e-mail (via rota do React).
 */
@Service
public class AppointmentActionService {

    private final AppointmentTokenService tokenService;
    private final AppointmentRepository repository;
    private final AppointmentService appointmentService;

    public AppointmentActionService(AppointmentTokenService tokenService,
                                    AppointmentRepository repository,
                                    AppointmentService appointmentService) {
        this.tokenService = tokenService;
        this.repository = repository;
        this.appointmentService = appointmentService;
    }

    /** Somente leitura: valida o token e devolve os dados para a tela de confirmação. */
    @Transactional(readOnly = true)
    public AppointmentActionPreviewResponse preview(String token) {
        AppointmentTokenPayload payload = tokenService.validate(token);
        Appointment appointment = loadMatching(payload);

        return new AppointmentActionPreviewResponse(
                payload.action(),
                payload.action().isAllowedFrom(appointment.getStatus()),
                appointment.getStatus(),
                appointment.getReservationCode(),
                appointment.getClient().getName(),
                appointment.getService().getName(),
                appointment.getProfessional().getName(),
                appointment.getDate(),
                appointment.getStartDateTime(),
                appointment.getEndDateTime(),
                payload.expiresAt()
        );
    }

    /** Confirma ou cancela o agendamento indicado pelo token. */
    @Transactional
    public AppointmentActionResponse execute(String token) {
        AppointmentTokenPayload payload = tokenService.validate(token);
        Appointment appointment = loadMatching(payload);

        if (!payload.action().isAllowedFrom(appointment.getStatus())) {
            throw new AppointmentActionNotAllowedException(
                    "Este agendamento está com status " + appointment.getStatus().getName()
                            + " e não pode mais ser alterado por este link.");
        }

        Appointment updated = appointmentService.atualizarStatus(appointment.getId(), payload.action().getTargetStatus());
        return new AppointmentActionResponse(payload.action(), updated.getStatus(), updated.getReservationCode());
    }

    private Appointment loadMatching(AppointmentTokenPayload payload) {
        Appointment appointment = repository.findById(payload.appointmentId()).orElse(null);
        if (!payload.matches(appointment)) {
            throw new InvalidTokenException(Reason.STALE,
                    "Este link não é mais válido porque o agendamento foi alterado. "
                            + "Entre em contato com o salão informando o código da reserva.");
        }
        return appointment;
    }
}
