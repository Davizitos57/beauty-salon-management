package com.ufop.salao_api.entities.enums;

import java.util.EnumSet;
import java.util.Set;

/**
 * Ações que o cliente pode executar a partir dos botões do e-mail de lembrete.
 */
public enum AppointmentAction {
    CONFIRM(AppointmentStatus.CONFIRMED, EnumSet.of(AppointmentStatus.SCHEDULED)),
    CANCEL(AppointmentStatus.DENIED, EnumSet.of(AppointmentStatus.SCHEDULED, AppointmentStatus.CONFIRMED));

    private final AppointmentStatus targetStatus;
    private final Set<AppointmentStatus> allowedFrom;

    AppointmentAction(AppointmentStatus targetStatus, Set<AppointmentStatus> allowedFrom) {
        this.targetStatus = targetStatus;
        this.allowedFrom = allowedFrom;
    }

    public AppointmentStatus getTargetStatus() {
        return targetStatus;
    }

    public boolean isAllowedFrom(AppointmentStatus currentStatus) {
        return allowedFrom.contains(currentStatus);
    }
}
