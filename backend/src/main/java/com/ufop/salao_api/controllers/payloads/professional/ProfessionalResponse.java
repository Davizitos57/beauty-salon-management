package com.ufop.salao_api.controllers.payloads.professional;

import com.ufop.salao_api.entities.Professional;

import java.util.List;
import java.util.UUID;

public record ProfessionalResponse(
        UUID id,
        String name,
        String email,
        String cellphoneNumber,
        boolean active,
        boolean admin,
        boolean mustChangePassword,
        List<UUID> serviceIds
) {
    public static ProfessionalResponse from(Professional p, List<UUID> serviceIds) {
        return new ProfessionalResponse(p.getId(), p.getName(), p.getEmail(), p.getCellphoneNumber(),
                p.isActive(), p.isAdmin(), p.isMustChangePassword(), serviceIds);
    }
}
