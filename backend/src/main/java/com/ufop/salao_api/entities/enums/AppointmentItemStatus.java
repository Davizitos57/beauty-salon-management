package com.ufop.salao_api.entities.enums;

public enum AppointmentItemStatus {
    SCHEDULED("AGENDADO"),
    CONFIRMED("CONFIRMADO"),
    CONCLUDED("CONCLUIDO"),
    CANCELED("CANCELADO");

    private final String name;

    AppointmentItemStatus(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }
}