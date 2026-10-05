package com.ufop.salao_api.controllers;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ufop.salao_api.controllers.payloads.review.ReviewRequest;
import com.ufop.salao_api.entities.Review;
import com.ufop.salao_api.services.ReviewService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/reviews")
public class ReviewController {

    @Autowired
    private ReviewService reviewService;

    @PostMapping
    public ResponseEntity<Review> criar(@Valid @RequestBody ReviewRequest request) {
        Review review = reviewService.criar(request.appointmentId(), request.nota(), request.comentario());
        return ResponseEntity.status(HttpStatus.CREATED).body(review);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Review> buscarPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(reviewService.buscarPorID(id));
    }

    @GetMapping("/appointment/{appointmentId}")
    public ResponseEntity<Review> buscarPorAgendamento(@PathVariable UUID appointmentId) {
        return ResponseEntity.ok(reviewService.buscarPorAgendamento(appointmentId));
    }
}