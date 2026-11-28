package com.ufop.salao_api.services;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.ufop.salao_api.controllers.payloads.appointment.AppointmentItemRequest;
import com.ufop.salao_api.controllers.payloads.appointment.AppointmentRequest;
import com.ufop.salao_api.controllers.payloads.appointment.AvailabilityResponse;
import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.AppointmentItem;
import com.ufop.salao_api.entities.Client;
import com.ufop.salao_api.entities.Professional;
import com.ufop.salao_api.entities.ProfessionalService;
import com.ufop.salao_api.entities.SalonService;
import com.ufop.salao_api.entities.Schedule;
import com.ufop.salao_api.entities.enums.AppointmentItemStatus;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.exception.RecursoNaoEncontradoException;
import com.ufop.salao_api.repositories.AppointmentItemRepository;
import com.ufop.salao_api.repositories.AppointmentRepository;
import com.ufop.salao_api.repositories.ProfessionalRepository;
import com.ufop.salao_api.repositories.ProfessionalServiceRepository;
import com.ufop.salao_api.repositories.ScheduleRepository;
import com.ufop.salao_api.repositories.ServiceRepository;

@Service
public class AppointmentService {

    @Autowired
    private AppointmentRepository repository;

    @Autowired
    private AppointmentItemRepository appointmentItemRepository;

    @Autowired
    private ClientService clientService;

    @Autowired
    private ServiceRepository serviceRepository;

    @Autowired
    private ProfessionalServiceRepository professionalServiceRepository;

    @Autowired
    private ProfessionalRepository professionalRepository;

    @Autowired
    private ScheduleRepository scheduleRepository;

    @Autowired
    private AppointmentHistoryService appointmentHistoryService;

    @Autowired
    AppointmentNotificationService appointmentNotificationService;

    private static final Logger log = LoggerFactory.getLogger(AppointmentService.class);

    @Transactional
    public Appointment createAppointment(AppointmentRequest request) {
        if (request == null) {
            throw new IllegalArgumentException(
                "Os dados do agendamento são obrigatórios"
            );
        }

        if (request.client() == null) {
            throw new IllegalArgumentException(
                "O cliente deve ser informado"
            );
        }

        if (request.items() == null || request.items().isEmpty()) {
            throw new IllegalArgumentException(
                "O agendamento deve possuir pelo menos um serviço"
            );
        }

    Client client = clientService.findOrCreateClient(request.client());

    Appointment appointment = new Appointment();
    appointment.setClient(client);
    appointment.setReservationCode(ReservationCodeGenerator.generate());
    appointment.setGeneralObservation(request.observations());

    List<AppointmentItem> itens = prepararItens(
        appointment,
        request.items()
    );

    Appointment savedAppointment = repository.save(appointment);

    List<AppointmentItem> itensSalvos =
        appointmentItemRepository.saveAll(itens);

    savedAppointment.setItems(itensSalvos);

    appointmentHistoryService.registrarCriacao(
        savedAppointment,
        itensSalvos
    );

    TransactionSynchronizationManager.registerSynchronization(
        new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    appointmentNotificationService.sendCreated(
                        savedAppointment,
                        itensSalvos
                    );
                } catch (Exception ex) {
                    log.error(
                        "Falha na confirmação do agendamento {}",
                        savedAppointment.getId(),
                        ex
                    );
                }
            }
        }
    );

    return savedAppointment;
}

    @Transactional(readOnly = true)
    public AvailabilityResponse getAvailableTimes(UUID serviceId, LocalDate date) {
        SalonService service = serviceRepository.findById(serviceId).orElseThrow(() -> new RuntimeException("Service not found"));

        int durationMinutes = service.getDuration();
        DayOfWeek dayOfWeek = date.getDayOfWeek();

        List<ProfessionalService> professionalServices = professionalServiceRepository.findByServiceId(serviceId);
        List<LocalTime> availableTimes = new ArrayList<>();

        for (ProfessionalService professionalService : professionalServices) {
            Professional professional = professionalService.getProfessional();
            UUID professionalId = professional.getId();
            List<Schedule> schedules = scheduleRepository.findByProfessionalIdAndDayOfWeek(professionalId, dayOfWeek);

            for (Schedule schedule : schedules) {
                if (!schedule.isActive()) {
                    continue;
                }

                if (schedule.isBlocked()) {
                    continue;
                }

                LocalTime start = schedule.getStartTime();
                LocalTime end = schedule.getEndTime();
                LocalTime current = start;

                while (!current.plusMinutes(durationMinutes).isAfter(end)) {
                    LocalDateTime appointmentStart = LocalDateTime.of(date, current);
                    LocalDateTime appointmentEnd = appointmentStart.plusMinutes(durationMinutes);
                    boolean hasConflict = hasAppointmentConflict(professionalId, appointmentStart, appointmentEnd);
                    if (!hasConflict) {
                        availableTimes.add(current);
                    }
                    current = current.plusMinutes(durationMinutes);
                }
            }
        }

        availableTimes = availableTimes.stream().distinct().sorted().toList();
        return new AvailabilityResponse(date, serviceId, durationMinutes, availableTimes);
    }


    private AppointmentItem montarItem(Appointment appointment, AppointmentItemRequest request) {
        if (request == null || request.serviceId() == null || request.professionalId() == null || request.date() == null || request.startTime() == null) {
            throw new IllegalArgumentException("Dados obrigatórios do item não informados");
        }

        SalonService service = serviceRepository.findById(request.serviceId())
            .orElseThrow(() -> new RecursoNaoEncontradoException("Serviço não encontrado"));

        Professional professional = professionalRepository.findById(request.professionalId())
            .orElseThrow(() -> new RecursoNaoEncontradoException("Profissional não encontrado"));

        if (!service.isActive() || !professional.isActive()) {
            throw new IllegalArgumentException("Serviço ou profissional inativo");
        }

        boolean habilitado = professionalServiceRepository.findByServiceId(service.getId()).stream()
            .anyMatch(ps -> ps.getProfessional() != null && ps.getProfessional().getId().equals(professional.getId()));

        if (!habilitado) {
            throw new IllegalArgumentException("Profissional não habilitado para este serviço");
        }

        if (service.getDuration() == null || service.getDuration() <= 0 || service.getPrice() == null || service.getPrice().signum() < 0) {
            throw new IllegalArgumentException("Preço ou duração do serviço inválidos");
        }

        LocalDateTime inicio = LocalDateTime.of(request.date(),request.startTime());
        LocalDateTime fim = inicio.plusMinutes(service.getDuration());
        AppointmentItem item = new AppointmentItem();

        item.setAppointment(appointment);
        item.setService(service);
        item.setProfessional(professional);
        item.setStartDateTime(inicio);
        item.setEndDateTime(fim);
        item.setPlannedDuration(service.getDuration());
        item.setAppliedPrice(service.getPrice());
        item.setObservation(request.observation());

        return item;
    }


    private void validarDisponibilidadeItem(AppointmentItem item, List<AppointmentItem> itensPreparados) {
        LocalDateTime inicio = item.getStartDateTime();
        LocalDateTime fim = item.getEndDateTime();
        UUID professionalId = item.getProfessional().getId();

        if (!inicio.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException( "O agendamento deve ser realizado para uma data futura");
        }

        if (!fim.isAfter(inicio) || !inicio.toLocalDate().equals(fim.toLocalDate())) {
            throw new IllegalArgumentException("Intervalo de atendimento inválido");
        }

        boolean horarioPermitido = scheduleRepository.findByProfessionalIdAndDayOfWeek(professionalId,inicio.getDayOfWeek()).stream()
            .anyMatch(schedule -> schedule.isActive() && !schedule.isBlocked() && schedule.getStartTime() != null && schedule.getEndTime() != null
                && !inicio.toLocalTime().isBefore(schedule.getStartTime()) && !fim.toLocalTime().isAfter(schedule.getEndTime()));

        if (!horarioPermitido) {
            throw new IllegalArgumentException("Profissional indisponível no horário solicitado");
        }

        if (hasAppointmentConflict(professionalId, inicio, fim)) {
            throw new IllegalArgumentException("Já existe um agendamento neste horário");
        }

        for (AppointmentItem outro : itensPreparados) {
            boolean mesmoProfissional = outro.getProfessional().getId().equals(professionalId);
            boolean sobreposicao = outro.getStartDateTime().isBefore(fim) && outro.getEndDateTime().isAfter(inicio);

            if (mesmoProfissional && sobreposicao) {
                throw new IllegalArgumentException("Existem serviços conflitantes na mesma reserva");
            }
        }
    }

    private List<AppointmentItem> prepararItens(Appointment appointment,List<AppointmentItemRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new IllegalArgumentException("O agendamento deve possuir pelo menos um serviço");
        }

        List<AppointmentItem> itensPreparados = new ArrayList<>();

        for (AppointmentItemRequest request : requests) {
            AppointmentItem item = montarItem(appointment, request);
            validarDisponibilidadeItem(item, itensPreparados);
            itensPreparados.add(item);
        }

        return itensPreparados;
    }

    private boolean hasAppointmentConflict(UUID professionalId, LocalDateTime start, LocalDateTime end) {
        return appointmentItemRepository.existsByProfessionalIdAndStartDateTimeLessThanAndEndDateTimeGreaterThanAndStatusNot(professionalId, end, start,
            AppointmentItemStatus.CANCELED);
    }


    @Transactional
    public Appointment updateAppointment(UUID id, AppointmentStatus novoStatus) {
        Appointment appointment = repository.findById(id)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento não encontrado"));

        if (novoStatus == null) {
            throw new IllegalArgumentException("O novo status é obrigatório");
        }

        AppointmentStatus statusAnterior = appointment.getStatus();

        if (statusAnterior == novoStatus) {
            throw new IllegalArgumentException("O agendamento já possui este status");
        }

        if (statusAnterior == AppointmentStatus.DENIED ||
            statusAnterior == AppointmentStatus.CONCLUDED) {
            throw new IllegalArgumentException("Não é possível alterar um agendamento finalizado");
        }

        if (novoStatus == AppointmentStatus.RESCHEDULED) {
            throw new IllegalArgumentException("O reagendamento exige a alteração dos horários dos serviços");
        }

        AppointmentItemStatus statusItem = switch (novoStatus) {
            case SCHEDULED, PENDING_CONFIRMATION -> AppointmentItemStatus.SCHEDULED;
            case CONFIRMED -> AppointmentItemStatus.CONFIRMED;
            case CONCLUDED -> AppointmentItemStatus.CONCLUDED;
            case DENIED -> AppointmentItemStatus.CANCELED;
            case RESCHEDULED -> throw new IllegalArgumentException("Reagendamento não disponível neste endpoint");
        };

        List<AppointmentItem> itens =
            appointmentItemRepository.findByAppointmentId(id);

        if (itens.isEmpty()) {
            throw new IllegalStateException("O agendamento não possui serviços associados");
        }

        for (AppointmentItem item : itens) {
            item.setStatus(statusItem);
        }

        appointmentItemRepository.saveAll(itens);
        appointment.setStatus(novoStatus);
        appointment.setItems(itens);
        Appointment atualizado = repository.save(appointment);
        appointmentHistoryService.registrarMudancaStatus(atualizado, statusAnterior, novoStatus);
        return atualizado;
    }
}