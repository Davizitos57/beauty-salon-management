package com.ufop.salao_api.services;

import com.ufop.salao_api.controllers.payloads.businesshours.BusinessHoursResponse;
import com.ufop.salao_api.controllers.payloads.businesshours.BusinessHoursUpdateRequest;
import com.ufop.salao_api.entities.BusinessHours;
import com.ufop.salao_api.repositories.BusinessHoursRepository;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class BusinessHoursServiceTest {

    private final BusinessHoursRepository repository = mock(BusinessHoursRepository.class);
    private final BusinessHoursService service = new BusinessHoursService(repository);

    @Test
    void deveListarOsSeteDiasDaSemana() {
        when(repository.findAll()).thenReturn(List.of());

        List<BusinessHoursResponse> resultado = service.listar();

        assertThat(resultado).hasSize(7);
        assertThat(resultado).extracting(BusinessHoursResponse::dayOfWeek)
            .containsExactly(DayOfWeek.values());
    }

    @Test
    void deveConsiderarFechadoDiaNaoConfigurado() {
        when(repository.findAll()).thenReturn(List.of());

        assertThat(service.listar()).allSatisfy(dia -> {
            assertThat(dia.open()).isFalse();
            assertThat(dia.startTime()).isNull();
            assertThat(dia.endTime()).isNull();
        });
    }

    @Test
    void deveListarHorarioCadastrado() {
        BusinessHours horario = new BusinessHours();
        horario.setDayOfWeek(DayOfWeek.TUESDAY);
        horario.setOpen(true);
        horario.setStartTime(LocalTime.of(8, 0));
        horario.setEndTime(LocalTime.of(18, 0));

        when(repository.findAll()).thenReturn(List.of(horario));

        BusinessHoursResponse resultado = service.listar().get(1);

        assertThat(resultado.dayOfWeek()).isEqualTo(DayOfWeek.TUESDAY);
        assertThat(resultado.open()).isTrue();
        assertThat(resultado.startTime()).isEqualTo(LocalTime.of(8, 0));
        assertThat(resultado.endTime()).isEqualTo(LocalTime.of(18, 0));
    }

    @Test
    void deveSalvarHorariosValidos() {
        when(repository.findById(any(DayOfWeek.class))).thenReturn(Optional.empty());
        when(repository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        List<BusinessHoursResponse> resultado = service.atualizar(criarRequestValido());

        assertThat(resultado).hasSize(7);
        assertThat(resultado.stream().filter(BusinessHoursResponse::open).count()).isEqualTo(5L);

        verify(repository).saveAll(anyList());
    }

    @Test
    void deveAtualizarHorarioExistente() {
        BusinessHours horario = new BusinessHours();
        horario.setDayOfWeek(DayOfWeek.TUESDAY);
        horario.setOpen(true);
        horario.setStartTime(LocalTime.of(8, 0));
        horario.setEndTime(LocalTime.of(18, 0));

        when(repository.findById(DayOfWeek.TUESDAY)).thenReturn(Optional.of(horario));
        when(repository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        var request = substituirDia(DayOfWeek.TUESDAY, true, "09:00", "17:00");
        service.atualizar(request);

        assertThat(horario.getStartTime()).isEqualTo(LocalTime.of(9, 0));
        assertThat(horario.getEndTime()).isEqualTo(LocalTime.of(17, 0));
    }

    @Test
    void deveLimparHorariosQuandoDiaForFechado() {
        when(repository.findById(any(DayOfWeek.class))).thenReturn(Optional.empty());
        when(repository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        var request = substituirDia(DayOfWeek.TUESDAY, false, "08:00", "18:00");
        BusinessHoursResponse resultado = service.atualizar(request).get(1);

        assertThat(resultado.open()).isFalse();
        assertThat(resultado.startTime()).isNull();
        assertThat(resultado.endTime()).isNull();
    }

    @Test
    void deveRejeitarQuantidadeInvalidaDeDias() {
        var request = new BusinessHoursUpdateRequest(List.of());

        assertThatThrownBy(() -> service.atualizar(request))
            .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(repository);
    }

    @Test
    void deveRejeitarDiasDuplicados() {
        var days = new ArrayList<>(criarRequestValido().days());
        days.set(1, days.get(0));
        var request = new BusinessHoursUpdateRequest(days);

        assertThatThrownBy(() -> service.atualizar(request))
            .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(repository);
    }

    @Test
    void deveRejeitarDiaAbertoSemHorarios() {
        var request = substituirDia(DayOfWeek.TUESDAY, true, null, null);

        assertThatThrownBy(() -> service.atualizar(request))
            .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(repository);
    }

    @Test
    void deveRejeitarAberturaPosteriorAoFechamento() {
        var request = substituirDia(DayOfWeek.TUESDAY, true, "18:00", "08:00");

        assertThatThrownBy(() -> service.atualizar(request))
            .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(repository);
    }

    @Test
    void deveRejeitarAberturaIgualAoFechamento() {
        var request = substituirDia(DayOfWeek.TUESDAY, true, "08:00", "08:00");

        assertThatThrownBy(() -> service.atualizar(request))
            .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(repository);
    }

    private BusinessHoursUpdateRequest criarRequestValido() {
        var days = Arrays.stream(DayOfWeek.values()).map(dia -> {
            boolean aberto = dia != DayOfWeek.MONDAY && dia != DayOfWeek.SUNDAY;
            return new BusinessHoursUpdateRequest.Day(
                dia, aberto, aberto ? LocalTime.of(8, 0) : null, aberto ? LocalTime.of(18, 0) : null
            );
        }).toList();

        return new BusinessHoursUpdateRequest(days);
    }

    private BusinessHoursUpdateRequest substituirDia(DayOfWeek dia, boolean aberto, String inicio, String fim) {
        var days = criarRequestValido().days().stream().map(atual -> {
            if (atual.dayOfWeek() != dia) {
                return atual;
            }
            return new BusinessHoursUpdateRequest.Day(
                dia, aberto, inicio != null ? LocalTime.parse(inicio) : null, fim != null ? LocalTime.parse(fim) : null
            );
        }).toList();
        
        return new BusinessHoursUpdateRequest(days);
    }
}