package com.ufop.salao_api.repositories;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ufop.salao_api.entities.Review;

public interface ReviewRepository extends JpaRepository<Review, UUID>{
    Optional<Review> findByAppointmentId(UUID appointmentId);
    boolean existsByAppointmentId(UUID appointmentId);
}
