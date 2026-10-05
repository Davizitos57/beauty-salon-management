package com.ufop.salao_api.services;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.Review;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.exception.RecursoNaoEncontradoException;
import com.ufop.salao_api.repositories.AppointmentRepository;
import com.ufop.salao_api.repositories.ReviewRepository;

@Service
public class ReviewService {

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Transactional
    public Review criar(UUID appointmentId, Integer nota, String comentario) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento não encontrado"));

        if (appointment.getStatus() != AppointmentStatus.CONCLUDED) {
            throw new IllegalArgumentException("Só é possível avaliar um atendimento concluído");
        }

        if (reviewRepository.existsByAppointmentId(appointmentId)) {
            throw new IllegalArgumentException("Este atendimento já possui uma avaliação");
        }

        Review review = new Review(appointment, nota, comentario);
        return reviewRepository.save(review);
    }

    @Transactional(readOnly = true)
    public Review buscarPorAgendamento(UUID appointmentId) {
        return reviewRepository.findByAppointmentId(appointmentId)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Avaliação não encontrada"));
    }

    @Transactional (readOnly = true)
    public Review buscarPorID(UUID reviewId) {
        return reviewRepository.findById(reviewId)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Avaliação não encontrada"));
    }
}