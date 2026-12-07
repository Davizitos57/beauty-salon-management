package com.ufop.salao_api.controllers;

import com.ufop.salao_api.services.CurrentUser;
import org.springframework.security.core.Authentication;
import com.ufop.salao_api.controllers.payloads.review.ReviewFormResponse;
import com.ufop.salao_api.controllers.payloads.review.ReviewListResponse;
import com.ufop.salao_api.controllers.payloads.review.ReviewRequest;
import com.ufop.salao_api.controllers.payloads.review.ReviewResponse;
import com.ufop.salao_api.controllers.payloads.review.PublicReviewListResponse;
import com.ufop.salao_api.entities.Review;
import com.ufop.salao_api.services.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    private final CurrentUser currentUser;

    public ReviewController(ReviewService reviewService, CurrentUser currentUser) {
        this.reviewService = reviewService;
        this.currentUser = currentUser;
    }

    @GetMapping("/form")
    public ResponseEntity<ReviewFormResponse> formulario(@RequestParam String token) {
        return ResponseEntity.ok(reviewService.getForm(token));
    }

    @PostMapping
    public ResponseEntity<ReviewResponse> criar(@Valid @RequestBody ReviewRequest request) {
        Review review = reviewService.criar(request.token(), request.nota(), request.comentario());
        return ResponseEntity.status(HttpStatus.CREATED).body(ReviewResponse.from(review));
    }

    @GetMapping
    public ResponseEntity<ReviewListResponse> listar(Authentication authentication) {
        return ResponseEntity.ok(currentUser.professional(authentication)
                .map(professional -> reviewService.listar(professional.getId()))
                .orElseGet(reviewService::listar));
    }

    @GetMapping("/public")
    public ResponseEntity<PublicReviewListResponse> listarPublicas() {
        return ResponseEntity.ok(reviewService.listarPublicas());
    }
}
