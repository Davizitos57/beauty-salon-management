package com.ufop.salao_api.controllers.payloads.dashboard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Métricas da tela de Dashboard do admin, calculadas para {@code referenceDate}.
 *
 * @param weekStart     segunda-feira da semana de {@code referenceDate}
 * @param weekEnd       domingo da semana de {@code referenceDate}
 * @param todayCount    agendamentos de {@code referenceDate}, exceto cancelados
 * @param weekCount     agendamentos da semana, exceto cancelados
 * @param pendingCount  agendamentos {@code PENDING_CONFIRMATION} de {@code referenceDate} em diante
 * @param weekRevenue   soma dos preços dos agendamentos confirmados e concluídos da semana
 * @param statusSummary total de agendamentos por status, na ordem do enum
 * @param todayAgenda   agenda de {@code referenceDate} sem cancelados, ordenada por horário
 */
public record DashboardResponse(
        LocalDate referenceDate,
        LocalDate weekStart,
        LocalDate weekEnd,
        long todayCount,
        long weekCount,
        long pendingCount,
        BigDecimal weekRevenue,
        List<StatusCount> statusSummary,
        List<DashboardAppointmentItem> todayAgenda,
        long pendingQuestions,
        ReviewSummary reviews
) {
}
