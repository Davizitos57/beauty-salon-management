package com.ufop.salao_api.services;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ufop.salao_api.controllers.payloads.appointment.AppointmentRequest;
import com.ufop.salao_api.controllers.payloads.appointment.AvailabilityResponse;
import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.Client;
import com.ufop.salao_api.entities.Professional;
import com.ufop.salao_api.entities.ProfessionalService;
import com.ufop.salao_api.entities.SalonService;
import com.ufop.salao_api.entities.Schedule;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.exception.RecursoNaoEncontradoException;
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

    @Transactional
    public Appointment createAppointment(AppointmentRequest request) {
        Optional<SalonService> optionalService = serviceRepository.findById(UUID.fromString(request.serviceId()));

        if (optionalService.isEmpty()) {
            throw new RuntimeException("O service selecionado não foi encontrado!");
        }

        SalonService service = optionalService.get();
        Client client = clientService.findOrCreateClient(request.client());

        String reservationCode = ReservationCodeGenerator.generate();
        ProfessionalService professionalService = professionalServiceRepository.findByServiceId(service.getId()).getFirst();

        LocalTime endTime = request.startTime().plusMinutes(service.getDuration());

        Appointment appointment = new Appointment(reservationCode, client, service, professionalService.getProfessional(), request.date(), request.startTime(), endTime, request.observations());

        Appointment savedAppointment = repository.save(appointment);
        appointmentHistoryService.registrarCriacao(savedAppointment);

        return savedAppointment;
    }

    @Transactional (readOnly = true)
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

                    boolean hasConflict = hasAppointmentConflict(professionalId, appointmentStart, appointmentEnd, date);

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

    private boolean hasAppointmentConflict(UUID professionalId, LocalDateTime start, LocalDateTime end, LocalDate date) {
        return !repository.findByProfessionalIdAndStartDateTimeLessThanAndEndDateTimeGreaterThanAndDateEquals(professionalId, LocalTime.of(end.getHour(), end.getMinute()), LocalTime.of(start.getHour(), start.getMinute()), date).isEmpty();
    }
        
    @Transactional
    public Appointment atualizarStatus(UUID id, AppointmentStatus novoStatus) {
        Appointment appointment = repository.findById(id)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento não encontrado"));

        AppointmentStatus statusAnterior = appointment.getStatus();

        if (statusAnterior == novoStatus) {
            throw new IllegalArgumentException("O agendamento já possui este status");
        }

        appointment.setStatus(novoStatus);
        Appointment appointmentAtualizado = repository.save(appointment);
        appointmentHistoryService.registrarMudancaStatus(appointmentAtualizado, statusAnterior, novoStatus);

        return appointmentAtualizado;
    }
}