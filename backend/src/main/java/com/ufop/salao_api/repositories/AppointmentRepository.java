package com.ufop.salao_api.repositories;

import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.Optional;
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
                and a.client.email is not null
                and trim(a.client.email) <> ''
                and lower(trim(a.client.email)) not like '%@example.com'
                and (select min(i.startDateTime) from AppointmentItem i where i.appointment = a) > :from
                and (select min(i.startDateTime) from AppointmentItem i where i.appointment = a) <= :to
                """)
        List<Appointment> findReminderCandidates(@Param("statuses") Collection<AppointmentStatus> statuses, @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

        @EntityGraph(attributePaths = "items")
        @Query("""
                select a from Appointment a
                where (select min(i.startDateTime) from AppointmentItem i where i.appointment = a) >= :from
                and (select min(i.startDateTime) from AppointmentItem i where i.appointment = a) < :to
                """)
        List<Appointment> findByFirstStartInRange(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

        @Query("""
                select count(a) from Appointment a
                where a.status = :status
                and (select min(i.startDateTime) from AppointmentItem i where i.appointment = a) >= :from
                """)
        long countByStatusAndFirstStartFrom(@Param("status") AppointmentStatus status, @Param("from") LocalDateTime from);

        @EntityGraph(attributePaths = {"items", "items.service", "items.professional", "client"})
        @Query("""
                select a from Appointment a
                where a.reviewRequestSentAt is null
                and a.status in (com.ufop.salao_api.entities.enums.AppointmentStatus.CONCLUDED,
                                com.ufop.salao_api.entities.enums.AppointmentStatus.CONFIRMED)
                and a.client.email is not null
                and trim(a.client.email) <> ''
                and lower(trim(a.client.email)) not like '%@example.com'
                and not exists (select 1 from Review r where r.appointment = a)
                and (select max(i.endDateTime) from AppointmentItem i where i.appointment = a) >= :startOfDay
                and (select max(i.endDateTime) from AppointmentItem i where i.appointment = a) <= :now
                """)
        List<Appointment> findReviewRequestCandidates(@Param("startOfDay") LocalDateTime startOfDay, @Param("now") LocalDateTime now);
        long countByStatus(AppointmentStatus status);

        /** Trava a linha até o fim da transação, para ações simultâneas não se sobrescreverem. */
        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("select a from Appointment a where a.id = :id")
        Optional<Appointment> lockById(@Param("id") UUID id);

        @EntityGraph(attributePaths = "items")
        @Query("""
                select a from Appointment a
                where exists (select 1 from AppointmentItem i where i.appointment = a
                        and i.professional.id = :professionalId
                        and i.startDateTime >= :from and i.startDateTime < :to)
                """)
        List<Appointment> findByProfessionalItemInRange(@Param("professionalId") UUID professionalId,
                        @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

        @EntityGraph(attributePaths = "items")
        @Query("""
                select a from Appointment a
                where exists (select 1 from AppointmentItem i where i.appointment = a
                        and i.professional.id = :professionalId)
                """)
        List<Appointment> findByProfessional(@Param("professionalId") UUID professionalId);
}