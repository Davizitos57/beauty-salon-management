package com.ufop.salao_api.support;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.Client;
import com.ufop.salao_api.entities.Professional;
import com.ufop.salao_api.entities.SalonService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public final class AppointmentFixtures {

    private AppointmentFixtures() {
    }

    public static Appointment appointment(LocalDate date, LocalTime start) {
        Client client = new Client();
        client.setName("Maria Clara Souza");
        client.setEmail("cliente@example.com");
        client.setCellphoneNumber("31999999999");

        SalonService service = new SalonService();
        service.setName("Corte feminino");
        service.setDuration(60);

        Professional professional = new Professional();
        professional.setName("Elisete");

        Appointment appointment = new Appointment("AGD-ABC234", client, service, professional,
                date, start, start.plusMinutes(60), null);
        appointment.setId(UUID.randomUUID());
        return appointment;
    }
}
