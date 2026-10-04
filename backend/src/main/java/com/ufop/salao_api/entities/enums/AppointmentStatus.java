package com.ufop.salao_api.entities.enums;

public enum AppointmentStatus {
    SCHEDULED("AGENDADO"),
    CONFIRMED("CONFIRMADO"),
    CONCLUDED("CONCLUIDO"),
    DENIED("CANCELADO"),
    RESCHEDULED("REAGENDADO");

    private final String name;

    AppointmentStatus(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }
}
