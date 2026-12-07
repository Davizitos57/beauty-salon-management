package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.AppointmentItem;
import com.ufop.salao_api.entities.enums.AppointmentItemStatus;

import java.util.List;
import java.util.UUID;

/**
 * O agendamento como uma profissional o enxerga: só os itens dela e o status calculado
 * sobre eles. É uma cópia para leitura, que nunca deve ser salva.
 */
public final class ProfessionalView {

    private ProfessionalView() {
    }

    public static Appointment of(Appointment appointment, UUID professionalId) {
        List<AppointmentItem> own = appointment.getItems().stream()
                .filter(item -> belongsTo(item, professionalId))
                .toList();

        Appointment view = new Appointment();
        view.setId(appointment.getId());
        view.setReservationCode(appointment.getReservationCode());
        view.setClient(appointment.getClient());
        view.setGeneralObservation(appointment.getGeneralObservation());
        view.setCreatedAt(appointment.getCreatedAt());
        view.setStatus(AppointmentStatusRules.derive(appointment.getStatus(), own));
        view.setItems(own);
        return view;
    }

    /** Há serviços ativos de outras profissionais no mesmo agendamento? */
    public static boolean isShared(Appointment appointment, UUID professionalId) {
        return appointment.getItems().stream()
                .anyMatch(item -> !belongsTo(item, professionalId)
                        && item.getStatus() != AppointmentItemStatus.CANCELED);
    }

    static boolean belongsTo(AppointmentItem item, UUID professionalId) {
        return item.getProfessional() != null && professionalId.equals(item.getProfessional().getId());
    }
}
