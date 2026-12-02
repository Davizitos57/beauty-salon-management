package com.ufop.salao_api.controllers.payloads.dashboard;

/**
 * @param average média das notas com 1 casa decimal; {@code null} quando não há avaliações
 * @param total   quantidade de avaliações
 */
public record ReviewSummary(Double average, long total) {
}
