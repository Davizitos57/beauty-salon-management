package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.AppointmentItem;
import com.ufop.salao_api.entities.enums.AppointmentItemStatus;
import com.ufop.salao_api.entities.enums.AppointmentStatus;

import java.util.List;

/** Status do agendamento a partir do status de cada serviço. */
public final class AppointmentStatusRules {

    private AppointmentStatusRules() {
    }

    public static AppointmentStatus derive(AppointmentStatus current, List<AppointmentItem> items) {
        List<AppointmentItemStatus> active = items.stream()
                .map(AppointmentItem::getStatus)
                .filter(status -> status != AppointmentItemStatus.CANCELED)
                .toList();
        if (active.isEmpty()) {
            return AppointmentStatus.DENIED;
        }
        if (active.stream().allMatch(status -> status == AppointmentItemStatus.CONCLUDED)) {
            return AppointmentStatus.CONCLUDED;
        }
        if (active.stream().allMatch(status -> status != AppointmentItemStatus.SCHEDULED)) {
            return AppointmentStatus.CONFIRMED;
        }
        return current;
    }
}
