package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.enums.AppointmentItemStatus;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.AppointmentItem;
import com.ufop.salao_api.entities.AppointmentHistory;
import com.ufop.salao_api.entities.enums.AppointmentHistoryType;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.exception.RecursoNaoEncontradoException;
import com.ufop.salao_api.repositories.AppointmentHistoryRepository;
import com.ufop.salao_api.repositories.AppointmentRepository;

@Service
public class AppointmentHistoryService {

    private final AppointmentHistoryRepository appointmentHistoryRepository;
    private final AppointmentRepository appointmentRepository;

    public AppointmentHistoryService(AppointmentHistoryRepository appointmentHistoryRepository, AppointmentRepository appointmentRepository) {
        this.appointmentHistoryRepository = appointmentHistoryRepository;
        this.appointmentRepository = appointmentRepository;
    }

    @Transactional
    public AppointmentHistory registrarMudancaStatus(Appointment appointment, AppointmentStatus previousStatus,AppointmentStatus newStatus) {
        AppointmentHistory history = new AppointmentHistory(appointment, AppointmentHistoryType.STATUS_CHANGED, previousStatus,newStatus, null,
            null, null, null, "Status do agendamento alterado"
        );
        return appointmentHistoryRepository.save(history);
    }

    @Transactional
    public AppointmentHistory registrarReagendamento(Appointment appointment, AppointmentStatus previousStatus, LocalDate previousDate, LocalTime previousTime,
        LocalDate newDate, LocalTime newTime) {
        return registrarReagendamento(appointment, previousStatus, previousDate, previousTime, newDate, newTime, null);
    }

    @Transactional
    public AppointmentHistory registrarReagendamento(Appointment appointment, AppointmentStatus previousStatus, LocalDate previousDate, LocalTime previousTime,
        LocalDate newDate, LocalTime newTime, String reason) {

        String descricao = "Agendamento reagendado"
            + (reason == null || reason.isBlank() ? "" : ": " + reason.trim());

        AppointmentHistory history = new AppointmentHistory(appointment, AppointmentHistoryType.RESCHEDULED, previousStatus, AppointmentStatus.RESCHEDULED,
                previousDate, previousTime, newDate, newTime, descricao);

        return appointmentHistoryRepository.save(history);
    }

    @Transactional
    public AppointmentHistory registrarAlteracaoObservacao(Appointment appointment) {
        AppointmentHistory history = new AppointmentHistory(appointment, AppointmentHistoryType.NOTES_UPDATED, null, null, null,
                null, null, null, "Observações do agendamento alteradas");

        return appointmentHistoryRepository.save(history);
    }

    @Transactional
    public AppointmentHistory registrarAcaoDaProfissional(Appointment appointment, AppointmentStatus previousStatus,
            String professionalName, AppointmentItemStatus itemStatus) {
        AppointmentHistory history = new AppointmentHistory(appointment, AppointmentHistoryType.STATUS_CHANGED,
                previousStatus, appointment.getStatus(), null, null, null, null,
                professionalName + " marcou os próprios serviços como " + itemStatus.getName());
        return appointmentHistoryRepository.save(history);
    }

    @Transactional(readOnly = true)
    public List<AppointmentHistory> buscarPorAgendamento(UUID appointmentId) {
        if (!appointmentRepository.existsById(appointmentId)) {
            throw new RecursoNaoEncontradoException("Agendamento não encontrado");
        }
        return appointmentHistoryRepository.findByAppointmentIdOrderByChangedAtAsc(appointmentId);
    }

    @Transactional(readOnly = true)
    public AppointmentHistory buscarPorId(UUID id) {
        return appointmentHistoryRepository.findById(id)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Histórico de agendamento não encontrado"));
    }

    @Transactional
    public AppointmentHistory registrarCriacao(Appointment appointment, List<AppointmentItem> itens) {
        if (itens == null || itens.isEmpty()) {
            throw new IllegalArgumentException("O agendamento deve possuir pelo menos um item");
        }
        String descricao = "Agendamento criado com " + itens.size() + (itens.size() == 1 ? " serviço" : " serviços");

        AppointmentHistory history = new AppointmentHistory(appointment, AppointmentHistoryType.CREATED, null,appointment.getStatus(),
            null, null, null, null, descricao);
        return appointmentHistoryRepository.save(history);
    }

}