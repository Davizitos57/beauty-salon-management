
package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.Review;
import com.ufop.salao_api.entities.enums.AppointmentAction;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.exception.AppointmentActionNotAllowedException;
import com.ufop.salao_api.repositories.AppointmentRepository;
import com.ufop.salao_api.repositories.ReviewRepository;
import com.ufop.salao_api.services.token.AppointmentTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Optional;

import static com.ufop.salao_api.support.AppointmentFixtures.appointment;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ReviewServiceTest {

    private final ReviewRepository reviewRepository = mock(ReviewRepository.class);
    private final AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);

    private final Clock clock = Clock.fixed(
            Instant.parse("2026-11-30T15:00:00Z"),
            ZoneId.of("America/Sao_Paulo")
    );

    private final AppointmentTokenService tokenService =
            new AppointmentTokenService(
                    "chave-exclusiva-de-testes-com-mais-de-32-bytes",
                    clock
            );

    private final ReviewService service = new ReviewService(
            reviewRepository,
            appointmentRepository,
            tokenService,
            clock
    );

    private Appointment agendamento;
    private String token;

    @BeforeEach
    void configurar() {
        agendamento = appointment(
                LocalDate.of(2026, 11, 25),
                LocalTime.of(14, 0)
        );
        agendamento.setStatus(AppointmentStatus.CONCLUDED);

        token = tokenService.generate(
                agendamento,
                AppointmentAction.REVIEW
        ).value();

        when(appointmentRepository.findById(agendamento.getId()))
                .thenReturn(Optional.of(agendamento));
    }

    @Test
    void deveCriarAvaliacaoNormalmente() {
        when(reviewRepository.saveAndFlush(any(Review.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Review review = service.criar(token, 5, " Excelente! ");

        assertThat(review.getNota()).isEqualTo(5);
        assertThat(review.getComentario()).isEqualTo("Excelente!");
        assertThat(review.getDataPostagem())
                .isEqualTo(LocalDate.of(2026, 11, 30));

        verify(reviewRepository).saveAndFlush(any(Review.class));
    }

    @Test
    void deveRejeitarAvaliacaoJaExistente() {
        when(reviewRepository.existsByAppointmentId(agendamento.getId()))
                .thenReturn(true);

        assertThatThrownBy(() -> service.criar(token, 5, "Ótimo"))
                .isInstanceOf(AppointmentActionNotAllowedException.class)
                .hasMessage("Este atendimento já foi avaliado.");

        verify(reviewRepository, never()).saveAndFlush(any());
    }

    @Test
    void deveTratarViolacaoDeUnicidadeComoAvaliacaoDuplicada() {
        DataIntegrityViolationException erro = new DataIntegrityViolationException(
                "Violação de unicidade",
                erroPostgres("23505", "ukvroos1rdslok15k6q2go3p15")
        );

        when(reviewRepository.saveAndFlush(any(Review.class)))
                .thenThrow(erro);

        assertThatThrownBy(() -> service.criar(token, 4, "Bom"))
                .isInstanceOf(AppointmentActionNotAllowedException.class)
                .hasMessage("Este atendimento já foi avaliado.");
    }

    @Test
    void naoDeveConfundirOutroErroComAvaliacaoDuplicada() {
        DataIntegrityViolationException erro = new DataIntegrityViolationException(
                "Outra restrição",
                erroPostgres("23505", "outra_restricao_unique")
        );

        when(reviewRepository.saveAndFlush(any(Review.class)))
                .thenThrow(erro);

        assertThatThrownBy(() -> service.criar(token, 4, "Bom"))
                .isSameAs(erro);
    }

    private static PSQLException erroPostgres(
            String sqlState,
            String constraint
    ) {
        ServerErrorMessage mensagem = mock(ServerErrorMessage.class);
        when(mensagem.getConstraint()).thenReturn(constraint);

        PSQLException exception = mock(PSQLException.class);
        when(exception.getSQLState()).thenReturn(sqlState);
        when(exception.getServerErrorMessage()).thenReturn(mensagem);

        return exception;
    }
}
