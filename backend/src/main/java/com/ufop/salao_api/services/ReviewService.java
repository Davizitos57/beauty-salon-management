package com.ufop.salao_api.services;

import java.util.function.Function;
import com.ufop.salao_api.controllers.payloads.action.AppointmentActionPreviewResponse;
import com.ufop.salao_api.controllers.payloads.review.ReviewFormResponse;
import com.ufop.salao_api.controllers.payloads.review.ReviewListResponse;
import com.ufop.salao_api.controllers.payloads.review.PublicReviewResponse;
import com.ufop.salao_api.controllers.payloads.review.PublicReviewListResponse;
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
import org.springframework.beans.factory.annotation.Value;
import org.postgresql.util.PSQLException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ReviewService {

    @Value("${app.reviews.include-demo:false}")
    private boolean includeDemo;

    private static final Set<UUID> DEMO_REVIEW_IDS = Set.of(
            UUID.fromString("0c79eafc-9e8b-fa31-bef7-21b6887cc167"),
            UUID.fromString("0ccf9cd0-5a5e-e72b-f7f8-f2dd410daef6"),
            UUID.fromString("ca83dc2b-10dd-7448-07ed-9e580615771b"),
            UUID.fromString("efbe1db4-30cd-4d80-9605-48c3da88f4e4"),
            UUID.fromString("e56f64c9-541e-7496-577c-983450615239"),
            UUID.fromString("7ec25622-48ef-0dee-d30e-488fd2df89e8")
    );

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
        return resumir(reviewRepository.findAllByOrderByDataPostagemDesc(), ReviewResponse::from);
    }

    /** Avaliações dos atendimentos da profissional, mostrando só os serviços dela. */
    @Transactional(readOnly = true)
    public ReviewListResponse listar(UUID professionalId) {
        return resumir(reviewRepository.findByProfessional(professionalId), review -> ReviewResponse.from(
                review, ProfessionalView.of(review.getAppointment(), professionalId)));
    }

    private ReviewListResponse resumir(List<Review> reviews, Function<Review, ReviewResponse> toResponse) {
        Map<Integer, Long> distribution = new LinkedHashMap<>();
        for (int n = 5; n >= 1; n--) {
            distribution.put(n, 0L);
        }
        reviews.forEach(r -> distribution.merge(r.getNota(), 1L, Long::sum));

        Double average = reviews.isEmpty() ? null
                : BigDecimal.valueOf(reviews.stream().mapToInt(Review::getNota).average().orElse(0))
                        .setScale(1, RoundingMode.HALF_UP).doubleValue();

        return new ReviewListResponse(average, reviews.size(), distribution,
                reviews.stream().map(toResponse).toList());
    }

    @Transactional(readOnly = true)
    public PublicReviewListResponse listarPublicas() {

        List<Review> reviews = reviewRepository.findAllByOrderByDataPostagemDesc().stream().filter(review -> includeDemo || !DEMO_REVIEW_IDS.contains(review.getId())).toList();

        Double average = reviews.isEmpty() ? null : BigDecimal.valueOf(
                reviews.stream()
                        .mapToInt(Review::getNota)
                        .average()
                        .orElse(0)
        ).setScale(1, RoundingMode.HALF_UP).doubleValue();

        boolean includesDemo = reviews.stream().anyMatch(review -> DEMO_REVIEW_IDS.contains(review.getId()));

        List<PublicReviewResponse> featuredReviews = reviews.stream()
                .filter(review -> review.getComentario() != null && !review.getComentario().isBlank())
                .limit(3)
                .map(review -> new PublicReviewResponse(
                        review.getId(),
                        DEMO_REVIEW_IDS.contains(review.getId())
                                ? review.getAppointment().getClient().getName()
                                : "Cliente do salão",
                        AppointmentSchedule.serviceNames(review.getAppointment()),
                        review.getNota(),
                        review.getComentario(),
                        review.getDataPostagem(),
                        DEMO_REVIEW_IDS.contains(review.getId())
                ))
                .toList();

        return new PublicReviewListResponse(average, reviews.size(), includesDemo, featuredReviews);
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
