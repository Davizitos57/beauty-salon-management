package com.ufop.salao_api.repositories;

import java.util.UUID;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Component;

import com.ufop.salao_api.entities.SalonService;

@Component
public interface ServiceRepository extends JpaRepository<SalonService, UUID> {
    List<SalonService> findByActiveTrue();
}
