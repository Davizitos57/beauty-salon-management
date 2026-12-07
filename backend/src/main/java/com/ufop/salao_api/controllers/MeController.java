package com.ufop.salao_api.controllers;

import com.ufop.salao_api.controllers.payloads.professional.*;
import com.ufop.salao_api.entities.Professional;
import com.ufop.salao_api.exception.RecursoNaoEncontradoException;
import com.ufop.salao_api.repositories.ScheduleRepository;
import com.ufop.salao_api.services.CurrentUser;
import com.ufop.salao_api.services.ProfessionalManagementService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Dados da própria pessoa logada: nenhuma rota recebe id. */
@RestController
@RequestMapping("/me")
public class MeController {

    private final CurrentUser currentUser;
    private final ScheduleRepository scheduleRepository;
    private final ProfessionalManagementService management;

    public MeController(CurrentUser currentUser, ScheduleRepository scheduleRepository,
            ProfessionalManagementService management) {
        this.currentUser = currentUser;
        this.scheduleRepository = scheduleRepository;
        this.management = management;
    }

    public record PasswordRequest(String currentPassword, String newPassword) {
    }

    public record ProfileResult(ProfessionalResponse profile, boolean reloginRequired) {
    }

    @GetMapping
    public ProfessionalResponse dados(Authentication authentication) {
        Professional account = account(authentication);
        return ProfessionalResponse.from(account, management.serviceIdsOf(account.getId()));
    }

    @PutMapping
    public ProfileResult atualizar(@Valid @RequestBody ProfileRequest request, Authentication authentication,
            HttpServletRequest http) {
        Professional account = account(authentication);
        Professional saved = management.updateOwn(account, request);
        // o e-mail é o login: se mudou, é preciso entrar de novo
        boolean relogin = !authentication.getName().equalsIgnoreCase(saved.getEmail());
        if (relogin) {
            endSession(http);
        }
        return new ProfileResult(ProfessionalResponse.from(saved, management.serviceIdsOf(saved.getId())), relogin);
    }

    @PutMapping("/password")
    public ResponseEntity<Void> trocarSenha(@RequestBody PasswordRequest request, Authentication authentication,
            HttpServletRequest http) {
        management.changeOwnPassword(account(authentication), request.currentPassword(), request.newPassword());
        endSession(http);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/schedule")
    public List<ScheduleSlot> expediente(Authentication authentication) {
        return ScheduleSlot.from(scheduleRepository.findByProfessionalId(account(authentication).getId()));
    }

    @PutMapping("/schedule")
    public ResponseEntity<Void> atualizarExpediente(@Valid @RequestBody ScheduleRequest request,
            Authentication authentication) {
        management.replaceSchedule(account(authentication).getId(), request.slots());
        return ResponseEntity.noContent().build();
    }

    private Professional account(Authentication authentication) {
        return currentUser.account(authentication)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Esta conta não tem cadastro de profissional"));
    }

    private static void endSession(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
    }
}
