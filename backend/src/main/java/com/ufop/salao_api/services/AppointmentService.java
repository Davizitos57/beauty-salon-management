package com.ufop.salao_api.services;

import com.ufop.salao_api.controllers.payloads.appointment.AppointmentRequest;
import com.ufop.salao_api.controllers.payloads.appointment.AvailabilityResponse;
import com.ufop.salao_api.entities.*;
import com.ufop.salao_api.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@org.springframework.stereotype.Service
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

    public Appointment createAppointment(AppointmentRequest request) {
        Optional<Service> optionalService = serviceRepository.findById(UUID.fromString(request.serviceId()));
        if (optionalService.isEmpty()) {
            throw new RuntimeException("O service selecionado não foi encontrado!");
        }
        Service service = optionalService.get();
        Client client = clientService.findOrCreateClient(request.client());

        String reservationCode = ReservationCodeGenerator.generate();
        ProfessionalService professionalService = professionalServiceRepository.findByServiceId(service.getId()).getFirst();

        LocalTime endTime = request.startTime().plusMinutes(service.getDuration());
        Appointment appointment = new Appointment(reservationCode, client, service, professionalService.getProfessional(), request.date(), request.startTime(), endTime, request.observations());
        return repository.save(appointment);
    }

    public AvailabilityResponse getAvailableTimes(UUID serviceId, LocalDate date) {
        Service service = serviceRepository.findById(serviceId).orElseThrow(() -> new RuntimeException("Service not found"));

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

}
