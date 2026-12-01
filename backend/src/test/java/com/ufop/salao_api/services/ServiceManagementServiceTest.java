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
}
