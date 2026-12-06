package com.ufop.salao_api.services;

import com.ufop.salao_api.controllers.payloads.service.ServiceRequest;
import com.ufop.salao_api.entities.SalonService;
import com.ufop.salao_api.entities.enums.Category;
import com.ufop.salao_api.repositories.ServiceRepository;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.UUID;
import java.util.Optional;
import com.ufop.salao_api.exception.RecursoNaoEncontradoException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ServiceManagementServiceTest {

    private final ServiceRepository repository = mock(ServiceRepository.class);

    private final ServiceManagementService service = new ServiceManagementService(repository);

    @Test
    void deveCadastrarServicoComDadosCorretos() {
        ServiceRequest request = new ServiceRequest(
                "  Corte feminino  ",
                "Corte de cabelo",
                "Atendimento com horário marcado",
                new BigDecimal("65.00"),
                45,
                Category.HAIR,
                true
        );

        when(repository.save(any(SalonService.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SalonService resultado = service.criar(request);

        assertThat(resultado.getName())
                .isEqualTo("Corte feminino");
        assertThat(resultado.getDescription())
                .isEqualTo("Corte de cabelo");
        assertThat(resultado.getObservations())
                .isEqualTo("Atendimento com horário marcado");
        assertThat(resultado.getPrice())
                .isEqualByComparingTo("65.00");
        assertThat(resultado.getDuration())
                .isEqualTo(45);
        assertThat(resultado.getCategory())
                .isEqualTo(Category.HAIR);
        assertThat(resultado.isPopular()).isTrue();
        assertThat(resultado.isActive()).isTrue();

        verify(repository, times(1)).save(resultado);
    }

    @Test
    void deveCadastrarServicoNaoPopularQuandoNaoInformado() {
        ServiceRequest request = new ServiceRequest(
                "Manicure",
                null,
                null,
                new BigDecimal("35.00"),
                30,
                Category.NAILS,
                null
        );

        when(repository.save(any(SalonService.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SalonService resultado = service.criar(request);

        assertThat(resultado.isPopular()).isFalse();
        assertThat(resultado.isActive()).isTrue();
        assertThat(resultado.getName()).isEqualTo("Manicure");

        verify(repository).save(resultado);
    }

    @Test
    void deveBuscarServicoPorId() {
        UUID id = UUID.randomUUID();

        SalonService salonService = new SalonService();
        salonService.setId(id);
        salonService.setName("Corte feminino");

        when(repository.findById(id))
                .thenReturn(Optional.of(salonService));

        SalonService resultado = service.buscarPorId(id);

        assertThat(resultado.getId()).isEqualTo(id);
        assertThat(resultado.getName()).isEqualTo("Corte feminino");

        verify(repository).findById(id);
    }

    @Test
    void deveRejeitarConsultaDeServicoInexistente() {
        UUID id = UUID.randomUUID();

        when(repository.findById(id))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscarPorId(id))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Serviço não encontrado");

        verify(repository).findById(id);
    }

    @Test
    void deveAtualizarServicoPreservandoIdEStatus() {
        UUID id = UUID.randomUUID();

        SalonService existente = new SalonService();
        existente.setId(id);
        existente.setName("Corte antigo");
        existente.setActive(false);

        ServiceRequest request = new ServiceRequest(
                "  Corte atualizado  ",
                "Nova descrição",
                "Nova observação",
                new BigDecimal("80.00"),
                60,
                Category.HAIR,
                true
        );

        when(repository.findById(id))
                .thenReturn(Optional.of(existente));

        when(repository.save(any(SalonService.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SalonService resultado = service.atualizar(id, request);

        assertThat(resultado.getId()).isEqualTo(id);
        assertThat(resultado.getName()).isEqualTo("Corte atualizado");
        assertThat(resultado.getPrice()).isEqualByComparingTo("80.00");
        assertThat(resultado.getDuration()).isEqualTo(60);
        assertThat(resultado.isPopular()).isTrue();
        assertThat(resultado.isActive()).isFalse();

        verify(repository).save(existente);
    }

    @Test
    void naoDeveAtualizarServicoInexistente() {
        UUID id = UUID.randomUUID();

        ServiceRequest request = new ServiceRequest(
                "Manicure",
                null,
                null,
                new BigDecimal("40.00"),
                30,
                Category.NAILS,
                false
        );

        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.atualizar(id, request))
                .isInstanceOf(RecursoNaoEncontradoException.class);

        verify(repository, never()).save(any(SalonService.class));
    }

    @Test
    void deveDesativarServicoSemExcluirDados() {
        UUID id = UUID.randomUUID();

        SalonService existente = new SalonService();
        existente.setId(id);
        existente.setName("Corte feminino");
        existente.setActive(true);

        when(repository.findById(id))
                .thenReturn(Optional.of(existente));

        when(repository.save(existente))
                .thenReturn(existente);

        SalonService resultado = service.alterarStatus(id, false);

        assertThat(resultado.isActive()).isFalse();
        assertThat(resultado.getId()).isEqualTo(id);
        assertThat(resultado.getName()).isEqualTo("Corte feminino");

        verify(repository).save(existente);
        verify(repository, never()).delete(any(SalonService.class));
    }

    @Test
    void deveReativarServico() {
        UUID id = UUID.randomUUID();

        SalonService existente = new SalonService();
        existente.setId(id);
        existente.setName("Manicure");
        existente.setActive(false);

        when(repository.findById(id))
                .thenReturn(Optional.of(existente));

        when(repository.save(existente))
                .thenReturn(existente);

        SalonService resultado = service.alterarStatus(id, true);

        assertThat(resultado.isActive()).isTrue();
        assertThat(resultado.getId()).isEqualTo(id);

        verify(repository).save(existente);
    }

}
