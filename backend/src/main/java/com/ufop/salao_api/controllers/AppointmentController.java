package com.ufop.salao_api.controllers;

import com.ufop.salao_api.controllers.payloads.appointment.AppointmentRequest;
import com.ufop.salao_api.controllers.payloads.appointment.AvailabilityResponse;
import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.services.AppointmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/appointments")
public class AppointmentController {

    @Autowired
    private AppointmentService appointmentService;

    @PostMapping
    public ResponseEntity<Appointment> createAppointment(@RequestBody AppointmentRequest request) {
        Appointment response = appointmentService.createAppointment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/availability")
    public ResponseEntity<AvailabilityResponse> getAvailableTimes(
            @RequestParam UUID serviceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date
    ) {

        AvailabilityResponse response =
                appointmentService.getAvailableTimes(serviceId, date);

        return ResponseEntity.ok(response);
    }

}
