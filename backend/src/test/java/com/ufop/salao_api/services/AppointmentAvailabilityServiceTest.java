package com.ufop.salao_api.services;

import com.ufop.salao_api.controllers.payloads.appointment.AvailabilityResponse;
import com.ufop.salao_api.entities.SalonService;
import com.ufop.salao_api.exception.RecursoNaoEncontradoException;
import com.ufop.salao_api.repositories.*;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class AppointmentAvailabilityServiceTest {

    private final ServiceRepository serviceRepository =
            mock(ServiceRepository.class);

    private final ProfessionalServiceRepository professionalServiceRepository =
            mock(ProfessionalServiceRepository.class);

    private final AppointmentService appointmentService =
            new AppointmentService(
                    mock(AppointmentRepository.class),
                    mock(AppointmentItemRepository.class),
                    mock(ClientService.class),
                    serviceRepository,
                    professionalServiceRepository,
                    mock(ProfessionalRepository.class),
                    mock(ScheduleRepository.class),
                    mock(AppointmentHistoryService.class),
                    mock(AppointmentNotificationService.class),
                    mock(ReviewRequestService.class),
                    Clock.systemDefaultZone()
            );

    private final LocalDate data = LocalDate.of(2026, 12, 10);

    @Test
    void naoDeveOferecerHorariosParaServicoInativo() {
        UUID id = UUID.randomUUID();

        SalonService servico = new SalonService();
        servico.setId(id);
        servico.setDuration(30);
        servico.setActive(false);

        when(serviceRepository.findById(id))
                .thenReturn(Optional.of(servico));

        assertThatThrownBy(() ->
                appointmentService.getAvailableTimes(id, data, null)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Serviço inativo");

        verifyNoInteractions(professionalServiceRepository);
    }

    @Test
    void deveRejeitarServicoInexistente() {
        UUID id = UUID.randomUUID();

        when(serviceRepository.findById(id))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                appointmentService.getAvailableTimes(id, data, null)
        )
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

        when(serviceRepository.findById(id))
                .thenReturn(Optional.of(servico));

        assertThatThrownBy(() ->
                appointmentService.getAvailableTimes(id, data, null)
        )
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

        when(serviceRepository.findById(id))
                .thenReturn(Optional.of(servico));

        when(professionalServiceRepository.findByServiceId(id))
                .thenReturn(List.of());

        AvailabilityResponse resultado =
                appointmentService.getAvailableTimes(id, data, null);

        assertThat(resultado.serviceId()).isEqualTo(id);
        assertThat(resultado.durationMinutes()).isEqualTo(30);
        assertThat(resultado.availableTimes()).isEmpty();
    }
}
