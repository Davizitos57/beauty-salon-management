package com.ufop.salao_api.services;

import com.ufop.salao_api.controllers.payloads.appointment.AppointmentRequest;
import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.Client;
import com.ufop.salao_api.entities.Service;
import com.ufop.salao_api.repositories.AppointmentRepository;
import com.ufop.salao_api.repositories.ServiceRepository;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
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

    public Appointment createAppointment(AppointmentRequest request) {
        Client client = clientService.findOrCreateClient(request.client());
        Optional<Service> optionalService = serviceRepository.findById(UUID.fromString(request.serviceId()));
        String reservationCode = ReservationCodeGenerator.generate();

        if (optionalService.isEmpty()) {
            throw new RuntimeException("O service selecionado não foi encontrado!");
        }

        Service service = optionalService.get();

        LocalDateTime endTime = request.startTime().plusMinutes(service.getDuration().toMinutes());
        Appointment appointment = new Appointment(reservationCode, client, service, request.professional(), request.startTime(), endTime, request.observations());

        return repository.save(appointment);
    }


}
