package com.ufop.salao_api.controllers.payloads.professional;

import com.ufop.salao_api.entities.Professional;

import java.util.List;
import java.util.UUID;

/**
 * O que uma profissional sem acesso de admin vê das colegas. Sem e-mail (é o login) e sem a
 * situação da senha: quem conhece a senha padrão poderia assumir a conta.
 */
public record ColleagueResponse(UUID id, String name, String cellphoneNumber, List<UUID> serviceIds) {

    public static ColleagueResponse from(Professional p, List<UUID> serviceIds) {
        return new ColleagueResponse(p.getId(), p.getName(), p.getCellphoneNumber(), serviceIds);
    }
}
