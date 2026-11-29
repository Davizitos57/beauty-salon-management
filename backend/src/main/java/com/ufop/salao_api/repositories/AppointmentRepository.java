package com.ufop.salao_api.repositories;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Component;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.enums.AppointmentStatus;

@Component
public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {

    @EntityGraph(attributePaths = "items")
    @Query("""
            select a from Appointment a
            where a.status in :statuses
              and a.reminderSentAt is null
              and (select min(i.startDateTime) from AppointmentItem i where i.appointment = a) > :from
              and (select min(i.startDateTime) from AppointmentItem i where i.appointment = a) <= :to
            """)
    List<Appointment> findReminderCandidates(
            @Param("statuses") Collection<AppointmentStatus> statuses,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );

    @EntityGraph(attributePaths = "items")
    @Query("""
            select a from Appointment a
            where (select min(i.startDateTime) from AppointmentItem i where i.appointment = a) >= :from
              and (select min(i.startDateTime) from AppointmentItem i where i.appointment = a) < :to
            """)
    List<Appointment> findByFirstStartInRange(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );

    @Query("""
            select count(a) from Appointment a
            where a.status = :status
              and (select min(i.startDateTime) from AppointmentItem i where i.appointment = a) >= :from
            """)
    long countByStatusAndFirstStartFrom(
            @Param("status") AppointmentStatus status,
            @Param("from") LocalDateTime from
    );

    long countByStatus(AppointmentStatus status);
}
