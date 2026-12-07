package com.ufop.salao_api.repositories;

import com.ufop.salao_api.entities.Professional;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProfessionalRepository extends JpaRepository<Professional, UUID> {

    Optional<Professional> findByEmailIgnoreCase(String email);

    Optional<Professional> findByCellphoneNumber(String cellphoneNumber);
}
