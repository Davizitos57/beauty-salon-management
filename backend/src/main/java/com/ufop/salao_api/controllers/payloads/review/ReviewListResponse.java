package com.ufop.salao_api.controllers.payloads.review;

import java.util.List;
import java.util.Map;

/**
 * @param average      média das notas com 1 casa decimal; {@code null} sem avaliações
 * @param distribution quantidade por nota, sempre com as chaves 1 a 5
 */
public record ReviewListResponse(
        Double average,
        long total,
        Map<Integer, Long> distribution,
        List<ReviewResponse> reviews
) {
}
