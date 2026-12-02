package com.ufop.salao_api.repositories;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ufop.salao_api.entities.AppointmentHistory;

public interface AppointmentHistoryRepository extends JpaRepository<AppointmentHistory, UUID>{
    List<AppointmentHistory> findByAppointmentIdOrderByChangedAtAsc(UUID appointmentId);
}
