package com.ufop.salao_api.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ProblemDetail tratarRecursoNaoEncontrado(
            RecursoNaoEncontradoException exception) {

        ProblemDetail problema = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);

        problema.setTitle("Recurso não encontrado");
        problema.setDetail(exception.getMessage());

        return problema;
    }

    /**
     * Token de confirmação/cancelamento inválido. O campo {@code code} permite
     * ao frontend escolher a mensagem: MALFORMED, BAD_SIGNATURE, EXPIRED ou STALE.
     */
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
    public ProblemDetail tratarAcaoNaoPermitida(AppointmentActionNotAllowedException exception) {

        ProblemDetail problema = ProblemDetail.forStatus(HttpStatus.CONFLICT);

        problema.setTitle("Ação não permitida");
        problema.setDetail(exception.getMessage());
        problema.setProperty("code", "ACTION_NOT_ALLOWED");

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
}
