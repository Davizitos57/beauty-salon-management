package com.ufop.salao_api.controllers;

import java.util.List;
import java.util.UUID;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ufop.salao_api.controllers.payloads.question.QuestionCreatedResponse;
import com.ufop.salao_api.controllers.payloads.question.QuestionAnswerRequest;
import com.ufop.salao_api.controllers.payloads.question.QuestionRequest;
import com.ufop.salao_api.controllers.payloads.question.QuestionAnswerResponse;
import com.ufop.salao_api.entities.enums.QuestionNotificationStatus;
import com.ufop.salao_api.services.QuestionNotificationService;

import com.ufop.salao_api.entities.Question;
import com.ufop.salao_api.entities.enums.QuestionStatus;
import com.ufop.salao_api.services.QuestionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/questions")
public class QuestionController {

    private final QuestionService questionService;
    private final QuestionNotificationService questionNotificationService;

    public QuestionController(QuestionService questionService, QuestionNotificationService questionNotificationService) {
        this.questionService = questionService;
        this.questionNotificationService = questionNotificationService;
    }

    @PostMapping
    public ResponseEntity<QuestionCreatedResponse> criar(@Valid @RequestBody QuestionRequest request) {
        Question question = questionService.criar(request.name(), request.cellphoneNumber(), request.email(), request.pergunta());
        QuestionCreatedResponse response = new QuestionCreatedResponse(question.getId(), question.getStatus());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PatchMapping("/{id}/answer")
    public ResponseEntity<QuestionAnswerResponse> responder(@PathVariable UUID id, @Valid @RequestBody QuestionAnswerRequest request) {
        Question question = questionService.responder(id, request.resposta());
        QuestionNotificationStatus notificationStatus;

        try {
            notificationStatus = questionNotificationService.sendAnswer(question);
        }
        catch (RuntimeException e) {
            log.error("Falha ao notificar a resposta da dúvida {}", question.getId(), e);
            notificationStatus = QuestionNotificationStatus.ERROR;
        }

        QuestionAnswerResponse response = new QuestionAnswerResponse(question.getId(), question.getResposta(), question.getStatus(),
            question.getDataResposta(), question.getContactPhone(), notificationStatus
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<Question>> listarTodos() {
        return ResponseEntity.ok(questionService.buscarTodas());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Question> buscarPorID(@PathVariable UUID id) {
        return ResponseEntity.ok(questionService.buscarPorID(id));
    }

    @GetMapping("/search/status")
    public ResponseEntity<List<Question>> buscarPorStatus(@RequestParam QuestionStatus questionStatus) {
        return ResponseEntity.ok(questionService.buscarPorStatus(questionStatus));
    }
}
