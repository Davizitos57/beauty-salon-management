package com.ufop.salao_api.controllers;

import com.ufop.salao_api.controllers.payloads.appointment.AppointmentRequest;
import com.ufop.salao_api.controllers.payloads.appointment.AppointmentResponse;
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

import jakarta.validation.Valid;

@RestController
@RequestMapping("/appointments")
public class AppointmentController {

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private AppointmentHistoryService appointmentHistoryService;

    @PostMapping
    public ResponseEntity<AppointmentResponse> criarAgendamento(@Valid @RequestBody AppointmentRequest request) {
        Appointment appointment = appointmentService.createAppointment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(AppointmentResponse.from(appointment));
    }

    @GetMapping("/availability")
    public ResponseEntity<AvailabilityResponse> verHorariosLivres(@RequestParam UUID serviceId, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        AvailabilityResponse response = appointmentService.getAvailableTimes(serviceId, date);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<List<AppointmentHistory>> buscarHistorico(@PathVariable UUID id) {
        return ResponseEntity.ok(appointmentHistoryService.buscarPorAgendamento(id));
    }

    //Limitar somente o admin e os profissionais envolvidos depois
    @PatchMapping("/{id}/status")
    public ResponseEntity<AppointmentResponse> atualizarStatus(@PathVariable UUID id, @RequestBody AppointmentStatusRequest request) {
        Appointment atualizado = appointmentService.updateAppointment(id, request.status());
        return ResponseEntity.ok(AppointmentResponse.from(atualizado));
    }

}
