package com.ufop.salao_api.controllers.payloads.review;

import java.util.List;

public record PublicReviewListResponse(Double average, long total, boolean includesDemo, List<PublicReviewResponse> reviews) {
}