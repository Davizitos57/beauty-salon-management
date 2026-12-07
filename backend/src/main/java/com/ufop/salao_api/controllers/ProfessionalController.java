package com.ufop.salao_api.controllers;

import com.ufop.salao_api.controllers.payloads.professional.*;
import com.ufop.salao_api.entities.Professional;
import com.ufop.salao_api.repositories.ScheduleRepository;
import com.ufop.salao_api.services.CurrentUser;
import com.ufop.salao_api.services.ProfessionalManagementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Gestão de profissionais; só admin (regra padrão do SecurityConfig), exceto a lista, que as
 * demais profissionais consultam sem os dados de acesso.
 */
@RestController
@RequestMapping("/professionals")
public class ProfessionalController {

    private final ProfessionalManagementService management;
    private final ScheduleRepository scheduleRepository;
    private final CurrentUser currentUser;

    public ProfessionalController(ProfessionalManagementService management, ScheduleRepository scheduleRepository,
            CurrentUser currentUser) {
        this.management = management;
        this.scheduleRepository = scheduleRepository;
        this.currentUser = currentUser;
    }

    public record StatusRequest(@NotNull Boolean active) {
    }

    @GetMapping
    public List<?> listar(Authentication authentication) {
        if (currentUser.professional(authentication).isPresent()) {
            return management.findAll().stream()
                    .filter(Professional::isActive)
                    .map(p -> ColleagueResponse.from(p, management.serviceIdsOf(p.getId())))
                    .toList();
        }
        return management.findAll().stream().map(this::toResponse).toList();
    }

    @GetMapping("/{id}")
    public ProfessionalResponse buscar(@PathVariable UUID id) {
        return toResponse(management.findById(id));
    }

    @PostMapping
    public ResponseEntity<ProfessionalResponse> cadastrar(@Valid @RequestBody ProfessionalRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(management.create(request)));
    }

    @PutMapping("/{id}")
    public ProfessionalResponse editar(@PathVariable UUID id, @Valid @RequestBody ProfessionalRequest request,
            Authentication authentication) {
        return toResponse(management.update(id, request, actingId(authentication)));
    }

    @PatchMapping("/{id}/status")
    public ProfessionalResponse alterarStatus(@PathVariable UUID id, @Valid @RequestBody StatusRequest request,
            Authentication authentication) {
        return toResponse(management.setActive(id, request.active(), actingId(authentication)));
    }

    @PostMapping("/{id}/reset-password")
    public ResponseEntity<Void> restaurarSenha(@PathVariable UUID id, Authentication authentication) {
        management.resetPassword(id, actingId(authentication));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/schedule")
    public List<ScheduleSlot> expediente(@PathVariable UUID id) {
        management.findById(id);
        return ScheduleSlot.from(scheduleRepository.findByProfessionalId(id));
    }

    @PutMapping("/{id}/schedule")
    public ResponseEntity<Void> atualizarExpediente(@PathVariable UUID id, @Valid @RequestBody ScheduleRequest request) {
        management.replaceSchedule(id, request.slots());
        return ResponseEntity.noContent().build();
    }

    private UUID actingId(Authentication authentication) {
        return currentUser.account(authentication).map(Professional::getId).orElse(null);
    }

    private ProfessionalResponse toResponse(Professional professional) {
        return ProfessionalResponse.from(professional, management.serviceIdsOf(professional.getId()));
    }
}
