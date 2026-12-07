package com.ufop.salao_api.services;

import com.ufop.salao_api.controllers.payloads.appointment.AppointmentItemRequest;
import com.ufop.salao_api.controllers.payloads.appointment.AppointmentRequest;
import com.ufop.salao_api.controllers.payloads.appointment.AvailabilityResponse;
import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.AppointmentItem;
import com.ufop.salao_api.entities.BusinessHours;
import com.ufop.salao_api.entities.Client;
import com.ufop.salao_api.entities.Professional;
import com.ufop.salao_api.entities.ProfessionalService;
import com.ufop.salao_api.entities.SalonService;
import com.ufop.salao_api.entities.Schedule;
import com.ufop.salao_api.entities.enums.AppointmentItemStatus;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.exception.RecursoNaoEncontradoException;
import com.ufop.salao_api.repositories.*;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class AppointmentAvailabilityServiceTest {

    private final AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
    private final AppointmentItemRepository appointmentItemRepository = mock(AppointmentItemRepository.class);
    private final ServiceRepository serviceRepository = mock(ServiceRepository.class);
    private final ProfessionalServiceRepository professionalServiceRepository = mock(ProfessionalServiceRepository.class);
    private final ScheduleRepository scheduleRepository = mock(ScheduleRepository.class);
    private final BusinessHoursRepository businessHoursRepository = mock(BusinessHoursRepository.class);

    private final AppointmentService appointmentService = new AppointmentService(
        appointmentRepository,
        appointmentItemRepository,
        mock(ClientService.class),
        serviceRepository,
        professionalServiceRepository,
        mock(ProfessionalRepository.class),
        scheduleRepository,
        mock(AppointmentHistoryService.class),
        mock(AppointmentNotificationService.class),
        mock(ReviewRequestService.class),
        businessHoursRepository,
        Clock.fixed(Instant.parse("2026-12-01T08:00:00Z"), ZoneOffset.UTC)
    );

    private final LocalDate data = LocalDate.of(2026, 12, 10);

    @Test
    void naoDeveOferecerHorariosParaServicoInativo() {
        UUID id = UUID.randomUUID();

        SalonService servico = new SalonService();
        servico.setId(id);
        servico.setDuration(30);
        servico.setActive(false);

        when(serviceRepository.findById(id)).thenReturn(Optional.of(servico));

        assertThatThrownBy(() -> appointmentService.getAvailableTimes(id, data, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Serviço inativo");

        verifyNoInteractions(professionalServiceRepository);
    }

    @Test
    void deveRejeitarServicoInexistente() {
        UUID id = UUID.randomUUID();

        when(serviceRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> appointmentService.getAvailableTimes(id, data, null))
            .isInstanceOf(RecursoNaoEncontradoException.class)
            .hasMessage("Serviço não encontrado");
    }

    @Test
    void deveRejeitarServicoComDuracaoInvalida() {
        UUID id = UUID.randomUUID();

        SalonService servico = new SalonService();
        servico.setId(id);
        servico.setDuration(0);
        servico.setActive(true);

        when(serviceRepository.findById(id)).thenReturn(Optional.of(servico));

        assertThatThrownBy(() -> appointmentService.getAvailableTimes(id, data, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Duração do serviço inválida");

        verifyNoInteractions(professionalServiceRepository);
    }

    @Test
    void deveManterConsultaParaServicoAtivo() {
        UUID id = UUID.randomUUID();

        SalonService servico = new SalonService();
        servico.setId(id);
        servico.setDuration(30);
        servico.setActive(true);

        when(serviceRepository.findById(id)).thenReturn(Optional.of(servico));
        when(professionalServiceRepository.findByServiceId(id)).thenReturn(List.of());

        AvailabilityResponse resultado = appointmentService.getAvailableTimes(id, data, null);

        assertThat(resultado.serviceId()).isEqualTo(id);
        assertThat(resultado.durationMinutes()).isEqualTo(30);
        assertThat(resultado.availableTimes()).isEmpty();
    }

    @Test
    void naoDeveOferecerHorariosQuandoSalaoEstiverFechado() {
        UUID id = prepararServico();
        configurarFuncionamento(false, null, null);

        AvailabilityResponse resultado = appointmentService.getAvailableTimes(id, data, null);

        assertThat(resultado.availableTimes()).isEmpty();
    }

    @Test
    void deveRespeitarHorarioDeFuncionamentoDoSalao() {
        UUID id = prepararServico();
        configurarFuncionamento(true, "09:00", "17:00");

        AvailabilityResponse resultado = appointmentService.getAvailableTimes(id, data, null);

        assertThat(resultado.availableTimes()).containsExactly(
            LocalTime.of(9, 0), LocalTime.of(10, 0), LocalTime.of(11, 0),
            LocalTime.of(13, 0), LocalTime.of(14, 0), LocalTime.of(15, 0), LocalTime.of(16, 0)
        );
    }

    @Test
    void deveRespeitarIntervaloDeAlmocoDoProfissional() {
        UUID id = prepararServico();
        configurarFuncionamento(true, "08:00", "18:00");

        AvailabilityResponse resultado = appointmentService.getAvailableTimes(id, data, null);

        assertThat(resultado.availableTimes()).containsExactly(
            LocalTime.of(8, 0), LocalTime.of(9, 0), LocalTime.of(10, 0), LocalTime.of(11, 0),
            LocalTime.of(13, 0), LocalTime.of(14, 0), LocalTime.of(15, 0), LocalTime.of(16, 0), LocalTime.of(17, 0)
        );
    }

    @Test
    void naoDeveOferecerServicoQueUltrapassaFechamento() {
        UUID id = prepararServico();
        configurarFuncionamento(true, "16:00", "16:30");

        AvailabilityResponse resultado = appointmentService.getAvailableTimes(id, data, null);

        assertThat(resultado.availableTimes()).isEmpty();
    }

    @Test
    void naoDeveOferecerHorariosSemFuncionamentoConfigurado() {
        UUID id = prepararServico();
        when(businessHoursRepository.findById(data.getDayOfWeek())).thenReturn(Optional.empty());

        AvailabilityResponse resultado = appointmentService.getAvailableTimes(id, data, null);

        assertThat(resultado.availableTimes()).isEmpty();
    }

    @Test
    void deveRejeitarAgendamentoQuandoSalaoEstiverFechado() {
        UUID id = prepararServico();
        configurarFuncionamento(false, null, null);

        var item = new AppointmentItemRequest(id, null, data, LocalTime.of(10, 0), null);
        var request = new AppointmentRequest(new Client(), null, List.of(item));

        assertThatThrownBy(() -> appointmentService.createAppointment(request))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Nenhum profissional disponível no horário solicitado");

        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void deveRejeitarAgendamentoQueUltrapassaFechamento() {
        UUID id = prepararServico();
        configurarFuncionamento(true, "09:00", "17:00");

        var item = new AppointmentItemRequest(id, null, data, LocalTime.of(16, 30), null);
        var request = new AppointmentRequest(new Client(), null, List.of(item));

        assertThatThrownBy(() -> appointmentService.createAppointment(request))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Nenhum profissional disponível no horário solicitado");

        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void naoDeveOferecerReagendamentoQuandoSalaoEstiverFechado() {
        UUID id = prepararReagendamento();
        configurarFuncionamento(false, null, null);

        var resultado = appointmentService.getRescheduleAvailability(id, data);

        assertThat(resultado.availableTimes()).isEmpty();
    }

    @Test
    void deveRespeitarExpedienteNaConsultaDeReagendamento() {
        UUID id = prepararReagendamento();
        configurarFuncionamento(true, "09:00", "17:00");

        var resultado = appointmentService.getRescheduleAvailability(id, data);

        assertThat(resultado.availableTimes()).containsExactly(
            LocalTime.of(9, 0), LocalTime.of(11, 0), LocalTime.of(13, 0),
            LocalTime.of(14, 0), LocalTime.of(15, 0), LocalTime.of(16, 0)
        );
    }

    @Test
    void deveRejeitarReagendamentoForaDoExpediente() {
        UUID id = prepararReagendamento();
        configurarFuncionamento(true, "09:00", "17:00");

        assertThatThrownBy(() -> appointmentService.rescheduleAppointment(id, data, LocalTime.of(16, 30), "Teste"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Profissional indisponível no horário solicitado");

        verify(appointmentRepository, never()).save(any());
        verify(appointmentItemRepository, never()).saveAll(anyList());
    }

    @Test
    void deveRespeitarExpedienteParaMultiplosServicos() {
        UUID primeiroServico = prepararServico();
        UUID segundoServico = prepararServico();
        configurarFuncionamento(true, "09:00", "17:00");

        var resultado = appointmentService.getAvailableTimes(List.of(primeiroServico, segundoServico), data);

        assertThat(resultado.durationMinutes()).isEqualTo(120);
        assertThat(resultado.availableTimes()).containsExactly(LocalTime.of(9, 0), LocalTime.of(13, 0), LocalTime.of(15, 0));
    }

    private UUID prepararServico() {
        UUID serviceId = UUID.randomUUID();

        SalonService servico = new SalonService();
        servico.setId(serviceId);
        servico.setDuration(60);
        servico.setPrice(BigDecimal.valueOf(50));
        servico.setActive(true);

        Professional profissional = new Professional();
        profissional.setId(UUID.randomUUID());
        profissional.setName("Profissional de teste");
        profissional.setActive(true);

        ProfessionalService vinculo = mock(ProfessionalService.class);
        when(vinculo.getProfessional()).thenReturn(profissional);

        when(serviceRepository.findById(serviceId)).thenReturn(Optional.of(servico));
        when(professionalServiceRepository.findByServiceId(serviceId)).thenReturn(List.of(vinculo));
        when(scheduleRepository.findByProfessionalIdAndDayOfWeek(profissional.getId(), data.getDayOfWeek()))
            .thenReturn(List.of(criarHorario("08:00", "12:00"), criarHorario("13:00", "18:00")));

        return serviceId;
    }

    private Schedule criarHorario(String inicio, String fim) {
        Schedule horario = new Schedule();
        horario.setDayOfWeek(data.getDayOfWeek());
        horario.setStartTime(LocalTime.parse(inicio));
        horario.setEndTime(LocalTime.parse(fim));
        horario.setActive(true);
        horario.setBlocked(false);

        return horario;
    }

    private void configurarFuncionamento(boolean aberto, String inicio, String fim) {
        BusinessHours horario = new BusinessHours();
        horario.setDayOfWeek(data.getDayOfWeek());
        horario.setOpen(aberto);
        horario.setStartTime(inicio != null ? LocalTime.parse(inicio) : null);
        horario.setEndTime(fim != null ? LocalTime.parse(fim) : null);

        when(businessHoursRepository.findById(data.getDayOfWeek())).thenReturn(Optional.of(horario));
    }

    private UUID prepararReagendamento() {
        UUID serviceId = prepararServico();
        UUID appointmentId = UUID.randomUUID();

        SalonService servico = serviceRepository.findById(serviceId).orElseThrow();
        Professional profissional = professionalServiceRepository.findByServiceId(serviceId).get(0).getProfessional();

        Appointment appointment = new Appointment();
        appointment.setId(appointmentId);
        appointment.setStatus(AppointmentStatus.CONFIRMED);

        AppointmentItem item = new AppointmentItem();
        item.setAppointment(appointment);
        item.setService(servico);
        item.setProfessional(profissional);
        item.setStatus(AppointmentItemStatus.CONFIRMED);
        item.setStartDateTime(data.atTime(10, 0));
        item.setEndDateTime(data.atTime(11, 0));

        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));
        when(appointmentItemRepository.findByAppointmentId(appointmentId)).thenReturn(List.of(item));

        return appointmentId;
    }
}
