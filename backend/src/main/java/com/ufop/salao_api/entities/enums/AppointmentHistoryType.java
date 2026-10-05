package com.ufop.salao_api.entities.enums;

public enum AppointmentHistoryType {
    CREATED("CRIADO"),
    STATUS_CHANGED("STATUS_MUDADO"),
    RESCHEDULED("REAGENDADO"),
    NOTES_UPDATED("OBSERVACOES_ATUALIZADAS");

    private final String name;

    AppointmentHistoryType(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }
}