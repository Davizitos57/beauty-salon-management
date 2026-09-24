package com.ufop.salao_api.repositories;

import com.ufop.salao_api.entities.Client;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
@Component
public interface ClientRepository extends JpaRepository<Client, UUID> {
    Client findByCellphoneNumber(String cellphoneNumber);
}
