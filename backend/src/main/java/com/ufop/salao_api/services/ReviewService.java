package com.ufop.salao_api.services;

import com.ufop.salao_api.controllers.payloads.action.AppointmentActionPreviewResponse;
import com.ufop.salao_api.controllers.payloads.review.ReviewFormResponse;
import com.ufop.salao_api.controllers.payloads.review.ReviewListResponse;
import com.ufop.salao_api.controllers.payloads.review.ReviewResponse;
import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.AppointmentItem;
import com.ufop.salao_api.entities.Review;
import com.ufop.salao_api.entities.enums.AppointmentAction;
import com.ufop.salao_api.exception.AppointmentActionNotAllowedException;
import com.ufop.salao_api.exception.InvalidTokenException;
import com.ufop.salao_api.exception.InvalidTokenException.Reason;
import com.ufop.salao_api.repositories.AppointmentRepository;
import com.ufop.salao_api.repositories.ReviewRepository;
import com.ufop.salao_api.services.token.AppointmentTokenPayload;
import com.ufop.salao_api.services.token.AppointmentTokenService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.postgresql.util.PSQLException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentTokenService tokenService;
    private final Clock clock;

    public ReviewService(ReviewRepository reviewRepository,
                         AppointmentRepository appointmentRepository,
                         AppointmentTokenService tokenService,
                         Clock clock) {
        this.reviewRepository = reviewRepository;
        this.appointmentRepository = appointmentRepository;
        this.tokenService = tokenService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ReviewFormResponse getForm(String token) {
        Appointment appointment = loadFromToken(token);
        boolean alreadyReviewed = reviewRepository.existsByAppointmentId(appointment.getId());
        boolean eligible = ReviewEligibility.isEligible(appointment, now());

        List<AppointmentItem> items = AppointmentSchedule.sortedItems(appointment);
        return new ReviewFormResponse(
                eligible && !alreadyReviewed,
                alreadyReviewed,
                appointment.getReservationCode(),
                appointment.getClient().getName(),
                AppointmentSchedule.serviceNames(appointment),
                AppointmentSchedule.professionalNames(appointment),
                items.get(0).getStartDateTime().toLocalDate(),
                items.get(0).getStartDateTime().toLocalTime(),
                items.stream()
                        .map(item -> new AppointmentActionPreviewResponse.Item(
                                item.getService().getName(),
                                item.getProfessional().getName(),
                                item.getStartDateTime(),
                                item.getEndDateTime()))
                        .toList());
    }

    @Transactional
    public Review criar(String token, Integer nota, String comentario) {
        Appointment appointment = loadFromToken(token);

        if (!ReviewEligibility.isEligible(appointment, now())) {
            throw new AppointmentActionNotAllowedException("Este atendimento ainda não pode ser avaliado.");
        }
        if (reviewRepository.existsByAppointmentId(appointment.getId())) {
            throw alreadyReviewed();
        }

        Review review = new Review(appointment, nota, normalize(comentario));
        review.setDataPostagem(LocalDate.now(clock));
        try {
            return reviewRepository.saveAndFlush(review);
        } catch (DataIntegrityViolationException e) {
            if (isDuplicateReview(e)) {
                throw alreadyReviewed();
            }

            throw e;
        }
    }

    @Transactional(readOnly = true)
    public ReviewListResponse listar() {
        List<Review> reviews = reviewRepository.findAllByOrderByDataPostagemDesc();

        Map<Integer, Long> distribution = new LinkedHashMap<>();
        for (int n = 5; n >= 1; n--) {
            distribution.put(n, 0L);
        }
        reviews.forEach(r -> distribution.merge(r.getNota(), 1L, Long::sum));

        Double average = reviews.isEmpty() ? null
                : BigDecimal.valueOf(reviews.stream().mapToInt(Review::getNota).average().orElse(0))
                        .setScale(1, RoundingMode.HALF_UP).doubleValue();

        return new ReviewListResponse(average, reviews.size(), distribution,
                reviews.stream().map(ReviewResponse::from).toList());
    }

    private Appointment loadFromToken(String token) {
        AppointmentTokenPayload payload = tokenService.validate(token);
        if (payload.action() != AppointmentAction.REVIEW) {
            throw new InvalidTokenException(Reason.MALFORMED, "Link inválido.");
        }
        Appointment appointment = appointmentRepository.findById(payload.appointmentId()).orElse(null);
        if (!payload.matches(appointment)) {
            throw new InvalidTokenException(Reason.STALE,
                    "Este link não é mais válido porque o agendamento foi alterado. "
                            + "Entre em contato com o salão informando o código da reserva.");
        }
        return appointment;
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    private static String normalize(String comentario) {
        return comentario == null || comentario.isBlank() ? null : comentario.trim();
    }

    private static AppointmentActionNotAllowedException alreadyReviewed() {
        return new AppointmentActionNotAllowedException("Este atendimento já foi avaliado.");
    }

    private static boolean isDuplicateReview(Throwable exception) {
        Throwable causa = exception;

        while (causa != null) {
            if (causa instanceof PSQLException erroPostgres && "23505".equals(erroPostgres.getSQLState()) && erroPostgres.getServerErrorMessage() != null
                    && "ukvroos1rdslok15k6q2go3p15".equals(erroPostgres.getServerErrorMessage().getConstraint())) {
                return true;
            }
            causa = causa.getCause();
        }

        return false;
    }
}
