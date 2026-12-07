package com.ufop.salao_api.professional;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.AppointmentItem;
import com.ufop.salao_api.entities.Professional;
import com.ufop.salao_api.entities.enums.AppointmentItemStatus;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import static com.ufop.salao_api.support.AppointmentFixtures.addItem;
import static com.ufop.salao_api.support.AppointmentFixtures.appointment;

/** Atendimento dividido: manicure da Juliana às 10h e corte da Camila às 14h. */
final class ProfessionalFixtures {

    static final LocalDate DAY = LocalDate.of(2026, 12, 10);

    final Professional juliana = professional("Juliana", "juliana@salao.test");
    final Professional camila = professional("Camila", "camila@salao.test");
    final Appointment shared = appointment(DAY, LocalTime.of(10, 0));
    final AppointmentItem nails = shared.getItems().get(0);
    final AppointmentItem hair;

    ProfessionalFixtures() {
        shared.getClient().setEmail("cliente@teste.com");
        nails.getService().setName("Manicure");
        nails.getService().setId(UUID.randomUUID());
        nails.setProfessional(juliana);
        nails.setAppliedPrice(new java.math.BigDecimal("40"));
        hair = addItem(shared, "Corte", "Camila", DAY.atTime(14, 0), 60);
        hair.getService().setId(UUID.randomUUID());
        hair.setProfessional(camila);
        hair.setAppliedPrice(new java.math.BigDecimal("80"));
        nails.setStatus(AppointmentItemStatus.SCHEDULED);
        hair.setStatus(AppointmentItemStatus.SCHEDULED);
    }

    static Professional professional(String name, String email) {
        Professional professional = new Professional();
        professional.setId(UUID.randomUUID());
        professional.setName(name);
        professional.setEmail(email);
        return professional;
    }
}
