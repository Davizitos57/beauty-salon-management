package com.ufop.salao_api.controllers;

import com.ufop.salao_api.controllers.payloads.appointment.AppointmentRequest;
import com.ufop.salao_api.controllers.payloads.appointment.AppointmentStatusRequest;
import com.ufop.salao_api.controllers.payloads.appointment.AvailabilityResponse;
import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.AppointmentHistory;
import com.ufop.salao_api.services.AppointmentHistoryService;
import com.ufop.salao_api.services.AppointmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/appointments")
public class AppointmentController {

    @Autowired
    private AppointmentService appointmentService;

    @Autowired 
    private AppointmentHistoryService appointmentHistoryService;

    @PostMapping
    public ResponseEntity<Appointment> createAppointment(@RequestBody AppointmentRequest request) {
        Appointment response = appointmentService.createAppointment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/availability")
    public ResponseEntity<AvailabilityResponse> getAvailableTimes(@RequestParam UUID serviceId, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        AvailabilityResponse response = appointmentService.getAvailableTimes(serviceId, date);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<List<AppointmentHistory>> buscarHistorico(@PathVariable UUID id) {
        return ResponseEntity.ok(appointmentHistoryService.buscarPorAgendamento(id));
    }

    //Limitar somente o admin e os profissionais envolvidos depois
    @PatchMapping("/{id}/status")
    public ResponseEntity<Appointment> atualizarStatus(@PathVariable UUID id, @RequestBody AppointmentStatusRequest request) {
        return ResponseEntity.ok(appointmentService.atualizarStatus(id, request.status()));
    }   

}
