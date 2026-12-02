package com.ufop.salao_api.repositories;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Component;

import com.ufop.salao_api.entities.Client;

@Component
public interface ClientRepository extends JpaRepository<Client, UUID> {
    Client findByCellphoneNumber(String cellphoneNumber);
}
