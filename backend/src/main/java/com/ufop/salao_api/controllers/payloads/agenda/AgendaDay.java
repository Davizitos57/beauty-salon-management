package com.ufop.salao_api.controllers.payloads.agenda;

import java.time.LocalDate;
import java.util.List;

public record AgendaDay(LocalDate date, AgendaSummary summary, List<AgendaAppointment> appointments) {
}
