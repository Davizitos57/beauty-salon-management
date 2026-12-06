package com.ufop.salao_api.exception;

public class AppointmentActionNotAllowedException extends RuntimeException {
    public AppointmentActionNotAllowedException(String message) {
        super(message);
    }
}
