package com.ufop.salao_api.professional;

import com.ufop.salao_api.controllers.payloads.professional.ProfessionalRequest;
import com.ufop.salao_api.controllers.payloads.professional.ScheduleSlot;
import com.ufop.salao_api.entities.*;
import com.ufop.salao_api.exception.ConflictException;
import com.ufop.salao_api.repositories.*;
import com.ufop.salao_api.services.ProfessionalManagementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.*;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ProfessionalManagementServiceTest {

    private static final String DEFAULT = "Padrao@Teste1";

    private final ProfessionalFixtures f = new ProfessionalFixtures();
    private final ProfessionalRepository professionals = mock(ProfessionalRepository.class);
    private final ProfessionalServiceRepository links = mock(ProfessionalServiceRepository.class);
    private final ServiceRepository services = mock(ServiceRepository.class);
    private final ScheduleRepository schedules = mock(ScheduleRepository.class);
    private final BusinessHoursRepository businessHours = mock(BusinessHoursRepository.class);
    private final AppointmentItemRepository items = mock(AppointmentItemRepository.class);
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);

    private final ProfessionalManagementService service = service(DEFAULT);

    private ProfessionalManagementService service(String defaultPassword) {
        return new ProfessionalManagementService(professionals, links, services, schedules, businessHours, items,
                encoder, Clock.fixed(Instant.parse("2026-12-06T12:00:00Z"), ZoneId.of("America/Sao_Paulo")),
                defaultPassword);
    }

    private final UUID serviceId = f.nails.getService().getId();

    private ProfessionalRequest request(boolean admin) {
        return new ProfessionalRequest("Nova", "Nova@Salao.test", "(31) 98888-7777", List.of(serviceId), admin);
    }

    @BeforeEach
    void setUp() {
        when(professionals.save(any())).thenAnswer(call -> call.getArgument(0));
        when(professionals.findById(f.juliana.getId())).thenReturn(Optional.of(f.juliana));
        when(services.findById(serviceId)).thenReturn(Optional.of(f.nails.getService()));
        BusinessHours open = new BusinessHours();
        open.setOpen(true);
        open.setStartTime(LocalTime.of(8, 0));
        open.setEndTime(LocalTime.of(18, 0));
        when(businessHours.findById(DayOfWeek.TUESDAY)).thenReturn(Optional.of(open));
        BusinessHours closed = new BusinessHours();
        closed.setOpen(false);
        when(businessHours.findById(DayOfWeek.SUNDAY)).thenReturn(Optional.of(closed));
        f.juliana.setCellphoneNumber("31911112222");
        f.juliana.setPassword(encoder.encode("senha-antiga-1"));
    }

    @Test
    void cadastraComSenhaPadraoETrocaObrigatoria() {
        Professional created = service.create(request(false));

        assertThat(created.getEmail()).isEqualTo("nova@salao.test");
        assertThat(created.getCellphoneNumber()).isEqualTo("31988887777");
        assertThat(encoder.matches(DEFAULT, created.getPassword())).isTrue();
        assertThat(created.isMustChangePassword()).isTrue();
        assertThat(created.isAdmin()).isFalse();
        verify(links).save(any(ProfessionalService.class));
    }

    @Test
    void semSenhaPadraoConfiguradaNaoCadastra() {
        assertThatThrownBy(() -> service("").create(request(false)))
                .hasMessageContaining("APP_DEFAULT_PROFESSIONAL_PASSWORD");
        verify(professionals, never()).save(any());
    }

    @Test
    void emailETelefoneNaoPodemRepetir() {
        when(professionals.findByEmailIgnoreCase("nova@salao.test")).thenReturn(Optional.of(f.camila));
        assertThatThrownBy(() -> service.create(request(false))).isInstanceOf(ConflictException.class);

        when(professionals.findByEmailIgnoreCase("nova@salao.test")).thenReturn(Optional.empty());
        when(professionals.findByCellphoneNumber("31988887777")).thenReturn(Optional.of(f.camila));
        assertThatThrownBy(() -> service.create(request(false))).isInstanceOf(ConflictException.class);
    }

    @Test
    void edicaoNaoMexeNaSenha() {
        String hash = f.juliana.getPassword();

        service.update(f.juliana.getId(), request(false), f.camila.getId());

        assertThat(f.juliana.getName()).isEqualTo("Nova");
        assertThat(f.juliana.getPassword()).isEqualTo(hash);
    }

    @Test
    void adminNaoRetiraOProprioPerfilNemSeDesativa() {
        f.juliana.setAdmin(true);

        assertThatThrownBy(() -> service.update(f.juliana.getId(), request(false), f.juliana.getId()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.setActive(f.juliana.getId(), false, f.juliana.getId()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void naoDesativaQuemTemHorarioFuturo() {
        when(items.findByProfessionalIdAndStartDateTimeAfterAndStatusIn(eq(f.juliana.getId()), any(), any()))
                .thenReturn(List.of(f.nails));

        assertThatThrownBy(() -> service.setActive(f.juliana.getId(), false, null))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("10/12");
        assertThat(f.juliana.isActive()).isTrue();
    }

    @Test
    void restauraASenhaPadraoDeOutraProfissional() {
        service.resetPassword(f.juliana.getId(), f.camila.getId());

        assertThat(encoder.matches(DEFAULT, f.juliana.getPassword())).isTrue();
        assertThat(f.juliana.isMustChangePassword()).isTrue();
        assertThatThrownBy(() -> service.resetPassword(f.juliana.getId(), f.juliana.getId()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void trocaDeSenhaExigeAAtualEUmaNovaDiferenteDaPadrao() {
        f.juliana.setMustChangePassword(true);

        assertThatThrownBy(() -> service.changeOwnPassword(f.juliana, "errada", "outra-senha-boa"))
                .hasMessageContaining("atual");
        assertThatThrownBy(() -> service.changeOwnPassword(f.juliana, "senha-antiga-1", DEFAULT))
                .hasMessageContaining("padrão");
        assertThatThrownBy(() -> service.changeOwnPassword(f.juliana, "senha-antiga-1", "curta"))
                .hasMessageContaining("8");

        service.changeOwnPassword(f.juliana, "senha-antiga-1", "outra-senha-boa");

        assertThat(encoder.matches("outra-senha-boa", f.juliana.getPassword())).isTrue();
        assertThat(f.juliana.isMustChangePassword()).isFalse();
    }

    @Test
    void substituiOExpedienteSemTocarNosAgendamentos() {
        service.replaceSchedule(f.juliana.getId(), List.of(
                new ScheduleSlot(DayOfWeek.TUESDAY, LocalTime.of(8, 0), LocalTime.of(12, 0), false),
                new ScheduleSlot(DayOfWeek.TUESDAY, LocalTime.of(13, 0), LocalTime.of(18, 0), false)));

        verify(schedules).deleteAll(any());
        ArgumentCaptor<Schedule> saved = ArgumentCaptor.forClass(Schedule.class);
        verify(schedules, times(2)).save(saved.capture());
        assertThat(saved.getValue().isActive()).isTrue();
        verifyNoInteractions(items);
    }

    @Test
    void recusaExpedienteInvalido() {
        var inverted = new ScheduleSlot(DayOfWeek.TUESDAY, LocalTime.of(12, 0), LocalTime.of(9, 0), false);
        var first = new ScheduleSlot(DayOfWeek.TUESDAY, LocalTime.of(8, 0), LocalTime.of(12, 0), false);
        var overlapping = new ScheduleSlot(DayOfWeek.TUESDAY, LocalTime.of(11, 0), LocalTime.of(15, 0), false);
        var late = new ScheduleSlot(DayOfWeek.TUESDAY, LocalTime.of(10, 0), LocalTime.of(19, 0), false);
        var closed = new ScheduleSlot(DayOfWeek.SUNDAY, LocalTime.of(10, 0), LocalTime.of(12, 0), false);
        UUID id = f.juliana.getId();

        assertThatThrownBy(() -> service.replaceSchedule(id, List.of(inverted))).hasMessageContaining("Terça");
        assertThatThrownBy(() -> service.replaceSchedule(id, List.of(first, overlapping))).hasMessageContaining("sobrep");
        assertThatThrownBy(() -> service.replaceSchedule(id, List.of(late))).hasMessageContaining("funcionamento");
        assertThatThrownBy(() -> service.replaceSchedule(id, List.of(closed))).hasMessageContaining("Domingo");
        verify(schedules, never()).deleteAll(any());
    }
}
