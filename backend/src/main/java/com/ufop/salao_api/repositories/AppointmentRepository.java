package com.ufop.salao_api.repositories;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Component;

import com.ufop.salao_api.entities.Appointment;

@Component
public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {
}