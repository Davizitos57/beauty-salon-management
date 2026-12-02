package com.ufop.salao_api.services;

import com.ufop.salao_api.controllers.payloads.dashboard.DashboardAppointmentItem;
import com.ufop.salao_api.controllers.payloads.dashboard.DashboardResponse;
import com.ufop.salao_api.controllers.payloads.dashboard.StatusCount;
import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.enums.AppointmentItemStatus;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.entities.enums.QuestionStatus;
import com.ufop.salao_api.repositories.AppointmentRepository;
import com.ufop.salao_api.repositories.QuestionRepository;
import com.ufop.salao_api.repositories.ReviewRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import static com.ufop.salao_api.entities.enums.AppointmentStatus.*;
import static com.ufop.salao_api.support.AppointmentFixtures.addItem;
import static com.ufop.salao_api.support.AppointmentFixtures.appointment;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DashboardServiceTest {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    // quinta-feira, 26/11/2026
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 26);
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 23);
    private static final LocalDate SUNDAY = LocalDate.of(2026, 11, 29);

    private final AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
    private final QuestionRepository questionRepository = mock(QuestionRepository.class);
    private final ReviewRepository reviewRepository = mock(ReviewRepository.class);

    private DashboardService serviceAt(LocalDateTime now) {
        return new DashboardService(appointmentRepository, questionRepository, reviewRepository,
                Clock.fixed(now.atZone(ZONE).toInstant(), ZONE));
    }

    private final DashboardService service = serviceAt(TODAY.atTime(10, 0));

    private void weekReturns(Appointment... appointments) {
        when(appointmentRepository.findByFirstStartInRange(any(), any())).thenReturn(List.of(appointments));
    }

    private static Appointment appt(LocalDate date, int hour, int minute, AppointmentStatus status, String price) {
        return appointment(date, LocalTime.of(hour, minute), status, price == null ? null : new BigDecimal(price));
    }

    @Test
    void calculaSemanaDeSegundaADomingo() {
        DashboardResponse response = service.getDashboard(null);

        assertThat(response.referenceDate()).isEqualTo(TODAY);
        assertThat(response.weekStart()).isEqualTo(MONDAY);
        assertThat(response.weekEnd()).isEqualTo(SUNDAY);
        // [segunda 00:00, segunda seguinte 00:00)
        verify(appointmentRepository).findByFirstStartInRange(MONDAY.atStartOfDay(), SUNDAY.plusDays(1).atStartOfDay());
    }

    @Test
    void semanaDeDomingoComecaNaSegundaAnterior() {
        DashboardResponse response = service.getDashboard(SUNDAY);

        assertThat(response.weekStart()).isEqualTo(MONDAY);
        assertThat(response.weekEnd()).isEqualTo(SUNDAY);
    }

    @Test
    void usaDataDoClockDoSalaoENaoUtc() {
        // 22:30 em Brasília = 01:30 do dia 27 em UTC
        DashboardResponse response = serviceAt(TODAY.atTime(22, 30)).getDashboard(null);

        assertThat(response.referenceDate()).isEqualTo(TODAY);
    }

    @Test
    void hojeESemanaIgnoramCancelados() {
        weekReturns(
                appt(TODAY, 9, 0, SCHEDULED, "10.00"),
                appt(TODAY, 10, 0, DENIED, "10.00"),
                appt(TODAY, 11, 0, PENDING_CONFIRMATION, "10.00"),
                appt(LocalDate.of(2026, 11, 24), 9, 0, CONFIRMED, "10.00"));

        DashboardResponse response = service.getDashboard(null);

        assertThat(response.todayCount()).isEqualTo(2);
        assertThat(response.weekCount()).isEqualTo(3);
    }

    @Test
    void agendaDeHojeOrdenadaPorHorarioSemCancelados() {
        weekReturns(
                appt(TODAY, 15, 30, RESCHEDULED, "10.00"),
                appt(TODAY, 9, 0, PENDING_CONFIRMATION, "10.00"),
                appt(TODAY, 11, 0, DENIED, "10.00"),
                appt(LocalDate.of(2026, 11, 24), 8, 0, CONFIRMED, "10.00"));

        List<DashboardAppointmentItem> agenda = service.getDashboard(null).todayAgenda();

        assertThat(agenda).extracting(DashboardAppointmentItem::startTime)
                .containsExactly(LocalTime.of(9, 0), LocalTime.of(15, 30));
        DashboardAppointmentItem last = agenda.get(1);
        assertThat(last.durationMinutes()).isEqualTo(60);
        assertThat(last.endTime()).isEqualTo(LocalTime.of(16, 30));
        assertThat(last.serviceName()).isEqualTo("Corte feminino");
        assertThat(last.clientName()).isEqualTo("Maria Clara Souza");
        assertThat(last.professionalName()).isEqualTo("Elisete");
        assertThat(last.reservationCode()).isEqualTo("AGD-ABC234");
        assertThat(last.status()).isEqualTo(RESCHEDULED);
    }

    @Test
    void receitaSomaSoConfirmadosEConcluidos() {
        weekReturns(
                appt(TODAY, 9, 0, CONFIRMED, "50.00"),
                appt(MONDAY, 9, 0, CONCLUDED, "80.50"),
                appt(TODAY, 11, 0, PENDING_CONFIRMATION, "30.00"),
                appt(TODAY, 12, 0, DENIED, "100.00"));

        assertThat(service.getDashboard(null).weekRevenue()).isEqualByComparingTo("130.50");
    }

    @Test
    void agendamentoComVariosServicosViraUmaLinhaNaAgenda() {
        Appointment multi = appt(TODAY, 14, 0, CONFIRMED, "50.00");
        addItem(multi, "Escova", "Joana", TODAY.atTime(15, 0), 45).setAppliedPrice(new BigDecimal("30.00"));
        // fora de ordem: o primeiro serviço do dia é a manicure das 13:00
        addItem(multi, "Manicure", "Joana", TODAY.atTime(13, 0), 30).setAppliedPrice(new BigDecimal("20.00"));
        weekReturns(multi);

        DashboardResponse response = service.getDashboard(null);

        assertThat(response.todayCount()).isEqualTo(1);
        DashboardAppointmentItem row = response.todayAgenda().get(0);
        assertThat(row.startTime()).isEqualTo(LocalTime.of(13, 0));
        assertThat(row.endTime()).isEqualTo(LocalTime.of(15, 45));
        assertThat(row.durationMinutes()).isEqualTo(135);
        assertThat(row.serviceName()).isEqualTo("Manicure, Corte feminino, Escova");
        assertThat(row.professionalName()).isEqualTo("Joana, Elisete");
        assertThat(row.items()).extracting(DashboardAppointmentItem.Service::serviceName)
                .containsExactly("Manicure", "Corte feminino", "Escova");
        assertThat(response.weekRevenue()).isEqualByComparingTo("100.00");
    }

    @Test
    void receitaIgnoraServicoCancelado() {
        Appointment multi = appt(TODAY, 9, 0, CONFIRMED, "50.00");
        addItem(multi, "Escova", "Joana", TODAY.atTime(10, 0), 45)
                .setStatus(AppointmentItemStatus.CANCELED);
        weekReturns(multi);

        assertThat(service.getDashboard(null).weekRevenue()).isEqualByComparingTo("50.00");
    }

    @Test
    void receitaIgnoraServicoSemPreco() {
        weekReturns(
                appt(TODAY, 9, 0, CONFIRMED, null),
                appt(TODAY, 10, 0, CONCLUDED, "40.00"));

        assertThat(service.getDashboard(null).weekRevenue()).isEqualByComparingTo("40.00");
    }

    @Test
    void pendentesContaPendenteConfirmacaoDeHojeEmDiante() {
        when(appointmentRepository.countByStatusAndFirstStartFrom(PENDING_CONFIRMATION, TODAY.atStartOfDay())).thenReturn(3L);

        assertThat(service.getDashboard(null).pendingCount()).isEqualTo(3);
        verify(appointmentRepository).countByStatusAndFirstStartFrom(PENDING_CONFIRMATION, TODAY.atStartOfDay());
    }

    @Test
    void resumoPorStatusTrazOsSeisNaOrdemDoEnum() {
        when(appointmentRepository.countByStatus(PENDING_CONFIRMATION)).thenReturn(2L);
        when(appointmentRepository.countByStatus(RESCHEDULED)).thenReturn(1L);

        List<StatusCount> summary = service.getDashboard(null).statusSummary();

        assertThat(summary).extracting(StatusCount::status)
                .containsExactly(SCHEDULED, PENDING_CONFIRMATION, CONFIRMED, CONCLUDED, DENIED, RESCHEDULED);
        assertThat(summary).extracting(StatusCount::count).containsExactly(0L, 2L, 0L, 0L, 0L, 1L);
    }

    @Test
    void resumoDeAvaliacoesArredondaMedia() {
        when(reviewRepository.averageNota()).thenReturn(4.8666);
        when(reviewRepository.count()).thenReturn(128L);
        when(questionRepository.countByStatus(QuestionStatus.PENDING)).thenReturn(2L);

        DashboardResponse response = service.getDashboard(null);

        assertThat(response.reviews().average()).isEqualTo(4.9);
        assertThat(response.reviews().total()).isEqualTo(128);
        assertThat(response.pendingQuestions()).isEqualTo(2);
    }

    @Test
    void bancoVazioRetornaZerosSemNulls() {
        when(reviewRepository.averageNota()).thenReturn(null); // AVG de tabela vazia é NULL

        DashboardResponse response = service.getDashboard(null);

        assertThat(response.todayCount()).isZero();
        assertThat(response.weekCount()).isZero();
        assertThat(response.pendingCount()).isZero();
        assertThat(response.weekRevenue()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(response.todayAgenda()).isEmpty();
        assertThat(response.statusSummary()).hasSize(6);
        assertThat(response.pendingQuestions()).isZero();
        assertThat(response.reviews().average()).isNull();
        assertThat(response.reviews().total()).isZero();
    }
}
