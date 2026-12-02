package com.ufop.salao_api.repositories;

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

    /** Média das notas; {@code null} quando não há avaliações. */
    @Query("select avg(r.nota) from Review r")
    Double averageNota();
}
