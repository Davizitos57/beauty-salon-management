package com.ufop.salao_api.repositories;

import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.ufop.salao_api.entities.Review;

public interface ReviewRepository extends JpaRepository<Review, UUID>{
    Optional<Review> findByAppointmentId(UUID appointmentId);
    boolean existsByAppointmentId(UUID appointmentId);

    List<Review> findAllByOrderByDataPostagemDesc();

    /** Avaliações de atendimentos em que a profissional tem serviço não cancelado. */
    @Query("""
            select r from Review r
            where exists (select 1 from AppointmentItem i where i.appointment = r.appointment
                    and i.professional.id = :professionalId
                    and i.status <> com.ufop.salao_api.entities.enums.AppointmentItemStatus.CANCELED)
            order by r.dataPostagem desc
            """)
    List<Review> findByProfessional(@Param("professionalId") UUID professionalId);

    /** Média das notas; {@code null} quando não há avaliações. */
    @Query("select avg(r.nota) from Review r")
    Double averageNota();
}
