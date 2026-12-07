package com.ufop.salao_api.repositories;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ufop.salao_api.entities.AppointmentItem;
import com.ufop.salao_api.entities.enums.AppointmentItemStatus;

public interface AppointmentItemRepository extends JpaRepository<AppointmentItem, UUID> {

    List<AppointmentItem> findByAppointmentId(UUID appointmentId);

    boolean existsByAppointmentIdAndProfessionalId(UUID appointmentId, UUID professionalId);

    List<AppointmentItem> findByProfessionalIdAndStartDateTimeAfterAndStatusIn(UUID professionalId,
        LocalDateTime after, java.util.Collection<AppointmentItemStatus> statuses);

    boolean existsByProfessionalIdAndStartDateTimeLessThanAndEndDateTimeGreaterThanAndStatusNot(UUID professionalId, LocalDateTime endDateTime, LocalDateTime startDateTime,
        AppointmentItemStatus status);

    boolean existsByProfessionalIdAndStartDateTimeLessThanAndEndDateTimeGreaterThanAndStatusNotAndAppointmentIdNot(
        UUID professionalId, LocalDateTime endDateTime, LocalDateTime startDateTime,
        AppointmentItemStatus status, UUID appointmentId);
}
