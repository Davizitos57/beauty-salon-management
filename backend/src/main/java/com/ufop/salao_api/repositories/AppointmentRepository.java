package com.ufop.salao_api.repositories;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Component;

import com.ufop.salao_api.entities.Appointment;

@Component
public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {

    List<Appointment> findByProfessionalIdAndStartDateTimeLessThanAndEndDateTimeGreaterThanAndDateEquals(
            UUID professionalId,
            LocalTime endDateTime,
            LocalTime startDateTime,
            LocalDate date
    );
}
