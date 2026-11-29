package com.ufop.salao_api.entities.enums;

import java.util.EnumSet;
import java.util.Set;

public enum AppointmentAction {
    CONFIRM(AppointmentStatus.CONFIRMED,
            EnumSet.of(AppointmentStatus.SCHEDULED, AppointmentStatus.PENDING_CONFIRMATION, AppointmentStatus.RESCHEDULED)),
    CANCEL(AppointmentStatus.DENIED,
            EnumSet.of(AppointmentStatus.SCHEDULED, AppointmentStatus.PENDING_CONFIRMATION, AppointmentStatus.CONFIRMED,
                    AppointmentStatus.RESCHEDULED));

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
