package com.ufop.salao_api.controllers;

import com.ufop.salao_api.controllers.payloads.agenda.AgendaResponse;
import com.ufop.salao_api.controllers.payloads.agenda.AgendaView;
import com.ufop.salao_api.controllers.payloads.appointment.AppointmentRequest;
import com.ufop.salao_api.controllers.payloads.appointment.AppointmentRescheduleRequest;
import com.ufop.salao_api.controllers.payloads.appointment.AppointmentResponse;
import com.ufop.salao_api.controllers.payloads.appointment.AppointmentStatusRequest;
import com.ufop.salao_api.controllers.payloads.appointment.AvailabilityResponse;
import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.AppointmentHistory;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.services.AgendaService;
import com.ufop.salao_api.services.AppointmentHistoryService;
import com.ufop.salao_api.services.AppointmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.ArrayList;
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

    @Autowired
    private AgendaService agendaService;

    @PostMapping
    public ResponseEntity<AppointmentResponse> criarAgendamento(@Valid @RequestBody AppointmentRequest request) {
        Appointment appointment = appointmentService.createAppointment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(AppointmentResponse.from(appointment));
    }

    /**
     * Horários de início livres. Aceita {@code serviceIds} (repetido ou separado por vírgula) para
     * serviços feitos em sequência; {@code serviceId} segue valendo para um serviço só.
     * {@code professionalId} só vale com um serviço.
     */
    @GetMapping("/availability")
    public ResponseEntity<AvailabilityResponse> verHorariosLivres(
            @RequestParam(required = false) UUID serviceId,
            @RequestParam(required = false) List<UUID> serviceIds,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) UUID professionalId) {
        List<UUID> ids = new ArrayList<>();
        if (serviceIds != null) {
            ids.addAll(serviceIds);
        }
        if (serviceId != null && !ids.contains(serviceId)) {
            ids.add(0, serviceId);
        }
        if (ids.isEmpty()) {
            throw new IllegalArgumentException("Informe pelo menos um serviço");
        }

        if (ids.size() == 1) {
            return ResponseEntity.ok(appointmentService.getAvailableTimes(ids.get(0), date, professionalId));
        }
        if (professionalId != null) {
            throw new IllegalArgumentException("O profissional só pode ser informado para um único serviço");
        }
        return ResponseEntity.ok(appointmentService.getAvailableTimes(ids, date));
    }

    /**
     * Horários de início em que o agendamento inteiro pode ser remarcado no dia.
     */
    @GetMapping("/{id}/reschedule-availability")
    public ResponseEntity<AvailabilityResponse> verHorariosParaReagendar(@PathVariable UUID id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(appointmentService.getRescheduleAvailability(id, date));
    }

    @GetMapping("/agenda")
    public ResponseEntity<AgendaResponse> buscarAgenda(
            @RequestParam(defaultValue = "DAILY") AgendaView view,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(name = "status", required = false) List<AppointmentStatus> statuses,
            @RequestParam(required = false) UUID professionalId) {
        return ResponseEntity.ok(agendaService.getAgenda(view, date, statuses, professionalId));
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<List<AppointmentHistory>> buscarHistorico(@PathVariable UUID id) {
        return ResponseEntity.ok(appointmentHistoryService.buscarPorAgendamento(id));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<AppointmentResponse> atualizarStatus(@PathVariable UUID id, @RequestBody AppointmentStatusRequest request) {
        Appointment atualizado = appointmentService.updateAppointment(id, request.status());
        return ResponseEntity.ok(AppointmentResponse.from(atualizado));
    }

    @PatchMapping("/{id}/reschedule")
    public ResponseEntity<AppointmentResponse> reagendar(@PathVariable UUID id, @Valid @RequestBody AppointmentRescheduleRequest request) {
        Appointment reagendado = appointmentService.rescheduleAppointment(id, request.date(), request.startTime(), request.reason());
        return ResponseEntity.ok(AppointmentResponse.from(reagendado));
    }

}
