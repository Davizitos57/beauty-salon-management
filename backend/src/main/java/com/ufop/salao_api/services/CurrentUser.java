package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.Professional;
import com.ufop.salao_api.repositories.ProfessionalRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Quem está logado, para limitar os dados ao que é da profissional. */
@Component
public class CurrentUser {

    private final ProfessionalRepository professionalRepository;

    public CurrentUser(ProfessionalRepository professionalRepository) {
        this.professionalRepository = professionalRepository;
    }

    /** Cadastro de quem está logado (profissional ou admin do banco); vazio para a conta do ambiente. */
    public Optional<Professional> account(Authentication authentication) {
        return authentication == null
                ? Optional.empty()
                : professionalRepository.findByEmailIgnoreCase(authentication.getName())
                        .filter(Professional::isActive);
    }

    /**
     * A profissional logada; vazio para admin e visitante. Uma profissional que não possa ser
     * identificada é recusada, para nunca cair na visão sem filtro.
     */
    public Optional<Professional> professional(Authentication authentication) {
        if (authentication == null || authentication.getAuthorities().stream()
                .noneMatch(a -> "ROLE_PROFESSIONAL".equals(a.getAuthority()))) {
            return Optional.empty();
        }
        return Optional.of(professionalRepository.findByEmailIgnoreCase(authentication.getName())
                .filter(Professional::isActive)
                .orElseThrow(() -> new AccessDeniedException("Profissional sem acesso")));
    }
}
