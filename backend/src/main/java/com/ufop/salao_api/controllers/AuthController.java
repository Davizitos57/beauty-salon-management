package com.ufop.salao_api.controllers;

import com.ufop.salao_api.entities.Professional;
import com.ufop.salao_api.repositories.ProfessionalServiceRepository;
import com.ufop.salao_api.services.CurrentUser;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class AuthController {

    private final CurrentUser currentUser;
    private final ProfessionalServiceRepository professionalServiceRepository;

    public AuthController(CurrentUser currentUser, ProfessionalServiceRepository professionalServiceRepository) {
        this.currentUser = currentUser;
        this.professionalServiceRepository = professionalServiceRepository;
    }

    public record Session(String username, String role, String name, UUID professionalId, List<UUID> serviceIds,
            boolean mustChangePassword) {
    }

    @GetMapping("/auth/me")
    public Session me(Authentication authentication) {
        String username = authentication.getName();
        String role = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_PROFESSIONAL".equals(a.getAuthority())) ? "PROFESSIONAL" : "ADMIN";
        Professional account = currentUser.account(authentication).orElse(null);
        if (account == null) {
            return new Session(username, role, username, null, List.of(), false);
        }
        List<UUID> serviceIds = professionalServiceRepository.findByProfessionalId(account.getId()).stream()
                .map(link -> link.getService().getId())
                .toList();
        return new Session(username, role, account.getName(), account.getId(), serviceIds,
                account.isMustChangePassword());
    }
}
