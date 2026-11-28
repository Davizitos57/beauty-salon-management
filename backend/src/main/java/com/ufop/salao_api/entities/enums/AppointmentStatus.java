package com.ufop.salao_api.entities.enums;

public enum AppointmentStatus {
    SCHEDULED("AGENDADO"),
    /** Lembrete com os botões de confirmar/cancelar enviado; aguardando resposta do cliente. */
    PENDING_CONFIRMATION("PENDENTE_CONFIRMACAO"),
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
