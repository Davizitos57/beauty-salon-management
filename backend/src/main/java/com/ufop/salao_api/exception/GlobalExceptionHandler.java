package com.ufop.salao_api.exception;

import org.postgresql.util.PSQLException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final String CONSTRAINT_AGENDAMENTO = "appointment_items_no_overlap";

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ProblemDetail tratarRecursoNaoEncontrado(RecursoNaoEncontradoException exception) {

        ProblemDetail problema = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);

        problema.setTitle("Recurso não encontrado");
        problema.setDetail(exception.getMessage());

        return problema;
    }

    @ExceptionHandler(InvalidTokenException.class)
    public ProblemDetail tratarTokenInvalido(InvalidTokenException exception) {
        HttpStatus status = switch (exception.getReason()) {
            case EXPIRED, STALE -> HttpStatus.GONE;
            case MALFORMED, BAD_SIGNATURE -> HttpStatus.BAD_REQUEST;
        };

        ProblemDetail problema = ProblemDetail.forStatus(status);

        problema.setTitle("Link inválido ou expirado");
        problema.setDetail(exception.getMessage());
        problema.setProperty("code", exception.getReason().name());

        return problema;
    }

    @ExceptionHandler(AppointmentActionNotAllowedException.class)
    public ProblemDetail tratarAcaoNaoPermitida(
            AppointmentActionNotAllowedException exception) {

        ProblemDetail problema = ProblemDetail.forStatus(HttpStatus.CONFLICT);

        problema.setTitle("Ação não permitida");
        problema.setDetail(exception.getMessage());
        problema.setProperty("code", "ACTION_NOT_ALLOWED");

        return problema;
    }

    @ExceptionHandler(ConflictException.class)
    public ProblemDetail tratarConflito(ConflictException exception) {
        ProblemDetail problema = ProblemDetail.forStatus(HttpStatus.CONFLICT);

        problema.setTitle("Operação não permitida");
        problema.setDetail(exception.getMessage());

        return problema;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail tratarArgumentoInvalido(
            IllegalArgumentException exception) {

        ProblemDetail problema = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);

        problema.setTitle("Requisição inválida");
        problema.setDetail(exception.getMessage());

        return problema;
    }

    @ExceptionHandler({
            DataIntegrityViolationException.class,
            TransactionSystemException.class
    })
    public ProblemDetail tratarErroPersistencia(Exception exception) {

        if (conflitoHorario(exception)) {
            ProblemDetail problema = ProblemDetail.forStatus(HttpStatus.CONFLICT);

            problema.setTitle("Conflito de agendamento");
            problema.setDetail("Este profissional já possui um agendamento no horário solicitado.");
            problema.setProperty("code", "APPOINTMENT_TIME_CONFLICT");

            return problema;
        }

        ProblemDetail problema = ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);

        problema.setTitle("Erro interno");
        problema.setDetail("Não foi possível concluir a operação.");

        return problema;
    }

    private boolean conflitoHorario(Throwable exception) {
        Throwable causa = exception;

        while (causa != null) {
            if (causa instanceof PSQLException erroPostgres
                    && "23P01".equals(erroPostgres.getSQLState())
                    && erroPostgres.getServerErrorMessage() != null
                    && CONSTRAINT_AGENDAMENTO.equals(
                            erroPostgres.getServerErrorMessage().getConstraint()
                    )) {
                return true;
            }

            causa = causa.getCause();
        }

        return false;
    }
}
