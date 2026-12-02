package com.ufop.salao_api.services;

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
        LocalDate today = referenceDate != null ? referenceDate : LocalDate.now(clock);
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));

        List<Appointment> week = appointmentRepository
                .findByFirstStartInRange(weekStart.atStartOfDay(), weekEnd.plusDays(1).atStartOfDay()).stream()
                .filter(a -> a.getStatus() != AppointmentStatus.DENIED)
                .filter(a -> !a.getItems().isEmpty())
                .toList();

        List<DashboardAppointmentItem> todayAgenda = week.stream()
                .filter(a -> today.equals(AppointmentSchedule.firstStart(a).toLocalDate()))
                .sorted(Comparator.comparing(AppointmentSchedule::firstStart))
                .map(DashboardAppointmentItem::from)
                .toList();

        BigDecimal weekRevenue = week.stream()
                .filter(a -> REVENUE_STATUSES.contains(a.getStatus()))
                .flatMap(a -> a.getItems().stream())
                .filter(item -> item.getStatus() != AppointmentItemStatus.CANCELED)
                .map(AppointmentItem::getAppliedPrice)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long pendingCount = appointmentRepository.countByStatusAndFirstStartFrom(
                AppointmentStatus.PENDING_CONFIRMATION, today.atStartOfDay());

        List<StatusCount> statusSummary = Arrays.stream(AppointmentStatus.values())
                .map(status -> new StatusCount(status, appointmentRepository.countByStatus(status)))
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
                reviewSummary()
        );
    }

    private ReviewSummary reviewSummary() {
        Double average = reviewRepository.averageNota();
        Double rounded = average == null ? null
                : BigDecimal.valueOf(average).setScale(1, RoundingMode.HALF_UP).doubleValue();
        return new ReviewSummary(rounded, reviewRepository.count());
    }
}
