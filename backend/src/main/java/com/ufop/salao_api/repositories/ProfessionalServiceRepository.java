package com.ufop.salao_api.repositories;

import com.ufop.salao_api.entities.ProfessionalService;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProfessionalServiceRepository extends JpaRepository<ProfessionalService, UUID> {

    List<ProfessionalService> findByServiceId(UUID serviceId);

    List<ProfessionalService> findByProfessionalId(UUID professionalId);
}
