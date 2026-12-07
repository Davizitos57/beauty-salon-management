package com.ufop.salao_api.services;

import java.time.LocalDateTime;
import java.util.UUID;
import com.ufop.salao_api.entities.Review;
import com.ufop.salao_api.controllers.payloads.dashboard.DashboardAppointmentItem;
import com.ufop.salao_api.controllers.payloads.dashboard.DashboardResponse;
import com.ufop.salao_api.controllers.payloads.dashboard.ReviewSummary;
import com.ufop.salao_api.controllers.payloads.dashboard.StatusCount;
import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.AppointmentItem;
import com.ufop.salao_api.entities.enums.AppointmentItemStatus;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.entities.enums.QuestionStatus;
import com.ufop.salao_api.repositories.AppointmentRepository;
import com.ufop.salao_api.repositories.QuestionRepository;
import com.ufop.salao_api.repositories.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Calcula as métricas da tela de Dashboard do admin.
 *
 * <p>"Hoje" vem do {@link Clock} do salão (America/Sao_Paulo) e a semana vai de
 * segunda a domingo. Cada agendamento conta no dia do seu primeiro serviço.
 * Cancelados ({@code DENIED}) não entram em Hoje, Semana, Agenda nem Receita; a receita
 * soma o preço aplicado dos serviços não cancelados.
 */
@Service
public class DashboardService {

    private static final Set<AppointmentStatus> REVENUE_STATUSES =
            EnumSet.of(AppointmentStatus.CONFIRMED, AppointmentStatus.CONCLUDED);

    private final AppointmentRepository appointmentRepository;
    private final QuestionRepository questionRepository;
    private final ReviewRepository reviewRepository;
    private final Clock clock;

    public DashboardService(AppointmentRepository appointmentRepository,
                            QuestionRepository questionRepository,
                            ReviewRepository reviewRepository,
                            Clock clock) {
        this.appointmentRepository = appointmentRepository;
        this.questionRepository = questionRepository;
        this.reviewRepository = reviewRepository;
        this.clock = clock;
    }

    /**
     * @param referenceDate dia de referência; {@code null} usa a data atual do salão
     */
    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(LocalDate referenceDate) {
        return build(referenceDate, null);
    }

    /** Métricas só com os serviços de uma profissional; as dúvidas são as do salão. */
    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(LocalDate referenceDate, UUID professionalId) {
        return build(referenceDate, professionalId);
    }

    private DashboardResponse build(LocalDate referenceDate, UUID scope) {
        LocalDate today = referenceDate != null ? referenceDate : LocalDate.now(clock);
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));

        LocalDateTime from = weekStart.atStartOfDay();
        LocalDateTime to = weekEnd.plusDays(1).atStartOfDay();
        List<Appointment> found = scope == null
                ? appointmentRepository.findByFirstStartInRange(from, to)
                : appointmentRepository.findByProfessionalItemInRange(scope, from, to).stream()
                        .map(a -> ProfessionalView.of(a, scope))
                        .toList();
        List<Appointment> week = found.stream()
                .filter(a -> a.getStatus() != AppointmentStatus.DENIED)
                .filter(a -> !a.getItems().isEmpty())
                .toList();

        List<DashboardAppointmentItem> todayAgenda = week.stream()
                .filter(a -> today.equals(AppointmentSchedule.firstStart(a).toLocalDate()))
                .sorted(Comparator.comparing(AppointmentSchedule::firstStart))
                .map(DashboardAppointmentItem::from)
                .toList();

        // para a profissional vale o status de cada serviço dela
        BigDecimal weekRevenue = week.stream()
                .filter(a -> scope != null || REVENUE_STATUSES.contains(a.getStatus()))
                .flatMap(a -> a.getItems().stream())
                .filter(item -> scope == null
                        ? item.getStatus() != AppointmentItemStatus.CANCELED
                        : item.getStatus() == AppointmentItemStatus.CONFIRMED
                                || item.getStatus() == AppointmentItemStatus.CONCLUDED)
                .map(AppointmentItem::getAppliedPrice)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Appointment> own = scope == null ? List.of() : appointmentRepository.findByProfessional(scope).stream()
                .map(a -> ProfessionalView.of(a, scope))
                .toList();

        long pendingCount = scope == null
                ? appointmentRepository.countByStatusAndFirstStartFrom(
                        AppointmentStatus.PENDING_CONFIRMATION, today.atStartOfDay())
                : own.stream()
                        .filter(a -> a.getStatus() == AppointmentStatus.PENDING_CONFIRMATION)
                        .filter(a -> !AppointmentSchedule.firstStart(a).isBefore(today.atStartOfDay()))
                        .count();

        List<StatusCount> statusSummary = Arrays.stream(AppointmentStatus.values())
                .map(status -> new StatusCount(status, scope == null
                        ? appointmentRepository.countByStatus(status)
                        : own.stream().filter(a -> a.getStatus() == status).count()))
                .toList();
        return new DashboardResponse(
                today,
                weekStart,
                weekEnd,
                todayAgenda.size(),
                week.size(),
                pendingCount,
                weekRevenue,
                statusSummary,
                todayAgenda,
                questionRepository.countByStatus(QuestionStatus.PENDING),
                scope == null ? reviewSummary() : reviewSummary(scope)
        );
    }

    private ReviewSummary reviewSummary() {
        return new ReviewSummary(round(reviewRepository.averageNota()), reviewRepository.count());
    }

    private ReviewSummary reviewSummary(UUID professionalId) {
        List<Review> reviews = reviewRepository.findByProfessional(professionalId);
        Double average = reviews.isEmpty() ? null
                : reviews.stream().mapToInt(Review::getNota).average().orElse(0);
        return new ReviewSummary(round(average), reviews.size());
    }

    private static Double round(Double average) {
        return average == null ? null
                : BigDecimal.valueOf(average).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }
}
