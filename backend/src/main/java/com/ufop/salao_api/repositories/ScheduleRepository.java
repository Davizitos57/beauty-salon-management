package com.ufop.salao_api.repositories;

import com.ufop.salao_api.entities.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.DayOfWeek;
import java.util.List;
import java.util.UUID;

public interface ScheduleRepository extends JpaRepository<Schedule, UUID> {

    List<Schedule> findByProfessionalId(UUID professionalId);

    List<Schedule> findByProfessionalIdAndDayOfWeek(
            UUID professionalId,
            DayOfWeek dayOfWeek
    );
}
