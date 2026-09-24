package com.ufop.salao_api.repositories;

import com.ufop.salao_api.entities.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
@Component
public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {
}
