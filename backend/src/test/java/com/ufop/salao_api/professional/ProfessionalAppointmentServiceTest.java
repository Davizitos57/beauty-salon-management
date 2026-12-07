package com.ufop.salao_api.professional;

import com.ufop.salao_api.entities.BusinessHours;
import com.ufop.salao_api.entities.Schedule;
import com.ufop.salao_api.entities.enums.AppointmentItemStatus;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.exception.RecursoNaoEncontradoException;
import com.ufop.salao_api.repositories.*;
import com.ufop.salao_api.services.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.*;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProfessionalAppointmentServiceTest {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final String CANCELED_MESSAGE = "Este horário já foi cancelado e não pode ser alterado";

    private final ProfessionalFixtures f = new ProfessionalFixtures();
    private final AppointmentRepository repository = mock(AppointmentRepository.class);
    private final AppointmentItemRepository itemRepository = mock(AppointmentItemRepository.class);
    private final ScheduleRepository scheduleRepository = mock(ScheduleRepository.class);
    private final BusinessHoursRepository businessHoursRepository = mock(BusinessHoursRepository.class);

    private final AppointmentService service = new AppointmentService(
            repository, itemRepository, mock(ClientService.class), mock(ServiceRepository.class),
            mock(ProfessionalServiceRepository.class), mock(ProfessionalRepository.class), scheduleRepository,
            mock(AppointmentHistoryService.class), mock(AppointmentNotificationService.class),
            mock(ReviewRequestService.class), businessHoursRepository,
            Clock.fixed(ProfessionalFixtures.DAY.minusDays(3).atTime(9, 0).atZone(ZONE).toInstant(), ZONE));

    private final UUID id = f.shared.getId();

    @BeforeEach
    void setUp() {
        TransactionSynchronizationManager.initSynchronization();
        when(repository.findById(id)).thenReturn(Optional.of(f.shared));
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
        when(itemRepository.findByAppointmentId(id)).thenReturn(f.shared.getItems());

        BusinessHours hours = new BusinessHours();
        hours.setOpen(true);
        hours.setStartTime(LocalTime.of(8, 0));
        hours.setEndTime(LocalTime.of(18, 0));
        when(businessHoursRepository.findById(any())).thenReturn(Optional.of(hours));

        Schedule schedule = new Schedule();
        schedule.setActive(true);
        schedule.setStartTime(LocalTime.of(8, 0));
        schedule.setEndTime(LocalTime.of(18, 0));
        when(scheduleRepository.findByProfessionalIdAndDayOfWeek(any(), any())).thenReturn(List.of(schedule));
    }

    @AfterEach
    void tearDown() {
        TransactionSynchronizationManager.clearSynchronization();
    }

    @Test
    void confirmaSoAParteDelaEOGeralAguardaAColega() {
        service.changeStatusOfProfessional(id, f.juliana, AppointmentStatus.CONFIRMED);

        assertThat(f.nails.getStatus()).isEqualTo(AppointmentItemStatus.CONFIRMED);
        assertThat(f.hair.getStatus()).isEqualTo(AppointmentItemStatus.SCHEDULED);
        assertThat(f.shared.getStatus()).isEqualTo(AppointmentStatus.SCHEDULED);
        verify(repository).lockById(id);
    }

    @Test
    void geralViraConfirmadoQuandoAsDuasConfirmam() {
        service.changeStatusOfProfessional(id, f.juliana, AppointmentStatus.CONFIRMED);
        service.changeStatusOfProfessional(id, f.camila, AppointmentStatus.CONFIRMED);

        assertThat(f.shared.getStatus()).isEqualTo(AppointmentStatus.CONFIRMED);
    }

    @Test
    void geralViraConcluidoQuandoOsAtivosEstaoConcluidos() {
        f.hair.setStatus(AppointmentItemStatus.CANCELED);

        service.changeStatusOfProfessional(id, f.juliana, AppointmentStatus.CONCLUDED);

        assertThat(f.shared.getStatus()).isEqualTo(AppointmentStatus.CONCLUDED);
    }

    @Test
    void cancelarInformaOsItensCanceladosEGeralSoCaiComTodosCancelados() {
        var first = service.changeStatusOfProfessional(id, f.juliana, AppointmentStatus.DENIED);

        assertThat(first.canceledItems()).containsExactly(f.nails);
        assertThat(f.shared.getStatus()).isEqualTo(AppointmentStatus.SCHEDULED);

        service.changeStatusOfProfessional(id, f.camila, AppointmentStatus.DENIED);

        assertThat(f.shared.getStatus()).isEqualTo(AppointmentStatus.DENIED);
    }

    @ParameterizedTest
    @EnumSource(value = AppointmentStatus.class, names = {"CONFIRMED", "CONCLUDED", "DENIED"})
    void horarioCanceladoNaoPodeSerAlterado(AppointmentStatus target) {
        f.nails.setStatus(AppointmentItemStatus.CANCELED);

        assertThatThrownBy(() -> service.changeStatusOfProfessional(id, f.juliana, target))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(CANCELED_MESSAGE);
        assertThat(f.nails.getStatus()).isEqualTo(AppointmentItemStatus.CANCELED);
    }

    @Test
    void agendamentoCanceladoNaoPodeSerConfirmadoPeloAdmin() {
        f.shared.setStatus(AppointmentStatus.DENIED);

        assertThatThrownBy(() -> service.updateAppointment(id, AppointmentStatus.CONFIRMED))
                .hasMessage(CANCELED_MESSAGE);
    }

    @Test
    void confirmacaoGeralNaoReativaItemCancelado() {
        f.nails.setStatus(AppointmentItemStatus.CANCELED);

        service.updateAppointment(id, AppointmentStatus.CONFIRMED);

        assertThat(f.nails.getStatus()).isEqualTo(AppointmentItemStatus.CANCELED);
        assertThat(f.hair.getStatus()).isEqualTo(AppointmentItemStatus.CONFIRMED);
    }

    @Test
    void profissionalSemItemNaoEncontraOAgendamento() {
        var other = ProfessionalFixtures.professional("Renata", "renata@salao.test");

        assertThatThrownBy(() -> service.changeStatusOfProfessional(id, other, AppointmentStatus.CONFIRMED))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void reagendaSoOHorarioDela() {
        service.rescheduleOfProfessional(id, f.juliana, ProfessionalFixtures.DAY, LocalTime.of(11, 0), null);

        assertThat(f.nails.getStartDateTime()).isEqualTo(ProfessionalFixtures.DAY.atTime(11, 0));
        assertThat(f.hair.getStartDateTime()).isEqualTo(ProfessionalFixtures.DAY.atTime(14, 0));
        assertThat(f.shared.getStatus()).isEqualTo(AppointmentStatus.RESCHEDULED);
    }

    @Test
    void atendimentoDivididoNaoMudaDeDia() {
        LocalDate next = ProfessionalFixtures.DAY.plusDays(1);

        assertThatThrownBy(() -> service.rescheduleOfProfessional(id, f.juliana, next, LocalTime.of(11, 0), null))
                .hasMessageContaining("mesmo dia");
        assertThat(service.getRescheduleAvailability(id, next, f.juliana.getId()).availableTimes()).isEmpty();
    }

    @Test
    void horarioCanceladoNaoPodeSerReagendado() {
        f.nails.setStatus(AppointmentItemStatus.CANCELED);

        assertThatThrownBy(() -> service.rescheduleOfProfessional(
                id, f.juliana, ProfessionalFixtures.DAY, LocalTime.of(11, 0), null))
                .hasMessage(CANCELED_MESSAGE);
    }
}
