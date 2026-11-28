package com.ufop.salao_api.entities.enums;

import java.util.EnumSet;
import java.util.Set;

/**
 * Ações que o cliente pode executar a partir dos botões do e-mail de lembrete.
 */
public enum AppointmentAction {
    // SCHEDULED continua aceito para links de e-mails enviados antes de existir PENDING_CONFIRMATION.
    CONFIRM(AppointmentStatus.CONFIRMED,
            EnumSet.of(AppointmentStatus.SCHEDULED, AppointmentStatus.PENDING_CONFIRMATION)),
    CANCEL(AppointmentStatus.DENIED,
            EnumSet.of(AppointmentStatus.SCHEDULED, AppointmentStatus.PENDING_CONFIRMATION, AppointmentStatus.CONFIRMED));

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
