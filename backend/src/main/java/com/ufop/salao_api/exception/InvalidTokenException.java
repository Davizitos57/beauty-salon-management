package com.ufop.salao_api.exception;

public class InvalidTokenException extends RuntimeException {

    public enum Reason {
        /** Token ausente ou com formato inválido. */
        MALFORMED,
        /** Assinatura não confere: token adulterado ou gerado com outra chave. */
        BAD_SIGNATURE,
        /** Prazo de validade (12h) encerrado. */
        EXPIRED,
        /** Agendamento não existe mais ou teve data/horário alterados. */
        STALE
    }

    private final Reason reason;

    public InvalidTokenException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
