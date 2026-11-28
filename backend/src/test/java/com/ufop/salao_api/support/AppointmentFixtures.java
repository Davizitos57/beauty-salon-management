package com.ufop.salao_api.support;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.AppointmentItem;
import com.ufop.salao_api.entities.Client;
import com.ufop.salao_api.entities.Professional;
import com.ufop.salao_api.entities.SalonService;

import com.ufop.salao_api.entities.enums.AppointmentStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

public final class AppointmentFixtures {

    private AppointmentFixtures() {
    }

    /** Agendamento com um único serviço de 60 minutos. */
    public static Appointment appointment(LocalDate date, LocalTime start) {
        Client client = new Client();
        client.setName("Maria Clara Souza");
        client.setEmail("cliente@example.com");
        client.setCellphoneNumber("31999999999");

        Appointment appointment = new Appointment();
        appointment.setId(UUID.randomUUID());
        appointment.setReservationCode("AGD-ABC234");
        appointment.setClient(client);

        addItem(appointment, "Corte feminino", "Elisete", LocalDateTime.of(date, start), 60);
        return appointment;
    }

    public static Appointment appointment(LocalDate date, LocalTime start, AppointmentStatus status, BigDecimal price) {
        Appointment appointment = appointment(date, start);
        appointment.setStatus(status);
        AppointmentItem item = appointment.getItems().get(0);
        item.getService().setPrice(price);
        item.setAppliedPrice(price);
        return appointment;
    }

    /** Acrescenta um serviço ao agendamento. */
    public static AppointmentItem addItem(Appointment appointment, String serviceName, String professionalName,
                                          LocalDateTime start, int durationMinutes) {
        SalonService service = new SalonService();
        service.setName(serviceName);
        service.setDuration(durationMinutes);

        Professional professional = new Professional();
        professional.setName(professionalName);

        AppointmentItem item = new AppointmentItem();
        item.setId(UUID.randomUUID());
        item.setAppointment(appointment);
        item.setService(service);
        item.setProfessional(professional);
        item.setStartDateTime(start);
        item.setEndDateTime(start.plusMinutes(durationMinutes));
        item.setPlannedDuration(durationMinutes);
        item.setAppliedPrice(BigDecimal.ZERO);

        appointment.getItems().add(item);
        return item;
    }
}
