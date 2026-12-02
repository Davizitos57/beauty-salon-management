package com.ufop.salao_api.controllers;

import com.ufop.salao_api.controllers.payloads.action.AppointmentActionPreviewResponse;
import com.ufop.salao_api.controllers.payloads.action.AppointmentActionRequest;
import com.ufop.salao_api.controllers.payloads.action.AppointmentActionResponse;
import com.ufop.salao_api.services.AppointmentActionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoints consumidos pela rota do React {@code /agendamento/acao?token=...}.
 *
 * <p>O GET é somente leitura: leitores de e-mail/antivírus que abrem links
 * automaticamente não alteram o agendamento. A ação só ocorre no POST.
 */
@RestController
@RequestMapping("/appointments/actions")
public class AppointmentActionController {

    private final AppointmentActionService actionService;

    public AppointmentActionController(AppointmentActionService actionService) {
        this.actionService = actionService;
    }

    @GetMapping("/preview")
    public ResponseEntity<AppointmentActionPreviewResponse> preview(@RequestParam String token) {
        return ResponseEntity.ok(actionService.preview(token));
    }

    @PostMapping
    public ResponseEntity<AppointmentActionResponse> execute(@Valid @RequestBody AppointmentActionRequest request) {
        return ResponseEntity.ok(actionService.execute(request.token()));
    }
}
